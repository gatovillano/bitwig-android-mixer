package com.bitwig.androidmixer;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Lightweight RFC 6455 WebSocket server with zero external dependencies.
 */
public class SimpleWebSocketServer {
    private static final String WS_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";

    private final int port;
    private final Consumer<String> onMessage;
    private final Consumer<ClientConnection> onConnect;
    private final Consumer<String> logger;
    private final Set<ClientConnection> clients = ConcurrentHashMap.newKeySet();
    private final ExecutorService executor = Executors.newCachedThreadPool();

    private volatile boolean running = false;
    private ServerSocket serverSocket;

    public SimpleWebSocketServer(
            int port,
            Consumer<String> onMessage,
            Consumer<ClientConnection> onConnect,
            Consumer<String> logger) {
        this.port = port;
        this.onMessage = onMessage;
        this.onConnect = onConnect;
        this.logger = logger;
    }

    public void start() throws IOException {
        running = true;
        serverSocket = new ServerSocket(port, 16, InetAddress.getByName("0.0.0.0"));
        executor.submit(() -> {
            logger.accept("WebSocket server listening on port " + port);
            while (running) {
                try {
                    Socket socket = serverSocket.accept();
                    socket.setTcpNoDelay(true);
                    executor.submit(() -> handleClient(socket));
                } catch (IOException e) {
                    if (running) {
                        logger.accept("Accept error: " + e.getMessage());
                    }
                }
            }
        });
    }

    public void stop() {
        running = false;
        for (ClientConnection client : clients) {
            client.close();
        }
        clients.clear();
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
            }
        }
        executor.shutdownNow();
    }

    public void broadcast(String text) {
        if (clients.isEmpty()) {
            return;
        }
        byte[] frame = ClientConnection.encodeFrame(0x1, text.getBytes(StandardCharsets.UTF_8));
        for (ClientConnection client : clients) {
            if (!client.enqueueLatestFrame(frame)) {
                clients.remove(client);
                client.close();
            }
        }
    }

    public int getClientCount() {
        return clients.size();
    }

    private void handleClient(Socket socket) {
        ClientConnection conn = null;
        try {
            InputStream in = new BufferedInputStream(socket.getInputStream());
            OutputStream out = socket.getOutputStream();

            if (!performHandshake(in, out)) {
                socket.close();
                return;
            }

            socket.setSoTimeout(35000);
            conn = new ClientConnection(socket, out, () -> {
                clients.removeIf(c -> c.isClosed());
            });
            clients.add(conn);
            final ClientConnection activeConn = conn;
            executor.submit(activeConn::runSenderLoop);
            logger.accept("Android client connected: " + socket.getRemoteSocketAddress());
            if (onConnect != null) {
                onConnect.accept(conn);
            }

            while (running && !socket.isClosed() && !conn.isClosed()) {
                WsFrame frame = readFrame(in);
                if (frame == null) {
                    break;
                }
                if (frame.opcode == 0x8) {
                    // Close frame
                    break;
                } else if (frame.opcode == 0x9) {
                    // Ping -> Pong
                    conn.enqueueControlFrame(ClientConnection.encodeFrame(0xA, frame.payload));
                } else if (frame.opcode == 0xA) {
                    // Pong -> ignore
                } else if (frame.opcode == 0x1) {
                    // Text frame
                    String msg = new String(frame.payload, StandardCharsets.UTF_8);
                    onMessage.accept(msg);
                }
            }
        } catch (Exception e) {
            if (running && conn != null && !conn.isClosed()) {
                logger.accept("Client read error: " + e.getMessage());
            }
        } finally {
            if (conn != null) {
                clients.remove(conn);
                conn.close();
                logger.accept("Android client disconnected");
            } else {
                try {
                    socket.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    private boolean performHandshake(InputStream in, OutputStream out) throws Exception {
        StringBuilder request = new StringBuilder();
        int prev = -1;
        int cur;
        while ((cur = in.read()) != -1) {
            request.append((char) cur);
            if (request.length() >= 4 && request.substring(request.length() - 4).equals("\r\n\r\n")) {
                break;
            }
            if (request.length() > 8192) {
                return false;
            }
            prev = cur;
        }
        String key = null;
        for (String line : request.toString().split("\r\n")) {
            int colon = line.indexOf(':');
            if (colon > 0) {
                String headerName = line.substring(0, colon).trim();
                if (headerName.equalsIgnoreCase("Sec-WebSocket-Key")) {
                    key = line.substring(colon + 1).trim();
                    break;
                }
            }
        }
        if (key == null) {
            return false;
        }
        MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
        byte[] hash = sha1.digest((key + WS_GUID).getBytes(StandardCharsets.US_ASCII));
        String accept = Base64.getEncoder().encodeToString(hash);

        String response = "HTTP/1.1 101 Switching Protocols\r\n"
                + "Upgrade: websocket\r\n"
                + "Connection: Upgrade\r\n"
                + "Sec-WebSocket-Accept: " + accept + "\r\n\r\n";
        out.write(response.getBytes(StandardCharsets.US_ASCII));
        out.flush();
        return true;
    }

    private WsFrame readFrame(InputStream in) throws IOException {
        int b1 = in.read();
        if (b1 == -1) return null;
        int b2 = in.read();
        if (b2 == -1) return null;

        int opcode = b1 & 0x0F;
        boolean masked = (b2 & 0x80) != 0;
        long length = b2 & 0x7F;

        if (length == 126) {
            int h = in.read();
            int l = in.read();
            if (h == -1 || l == -1) return null;
            length = ((h & 0xFF) << 8) | (l & 0xFF);
        } else if (length == 127) {
            length = 0;
            for (int i = 0; i < 8; i++) {
                int b = in.read();
                if (b == -1) return null;
                length = (length << 8) | (b & 0xFF);
            }
        }

        if (length > 1024 * 1024) {
            return null;
        }

        byte[] mask = new byte[4];
        if (masked) {
            if (!readFully(in, mask)) return null;
        }

        byte[] payload = new byte[(int) length];
        if (!readFully(in, payload)) return null;

        if (masked) {
            for (int i = 0; i < payload.length; i++) {
                payload[i] ^= mask[i % 4];
            }
        }
        return new WsFrame(opcode, payload);
    }

    private boolean readFully(InputStream in, byte[] buf) throws IOException {
        int offset = 0;
        while (offset < buf.length) {
            int read = in.read(buf, offset, buf.length - offset);
            if (read == -1) return false;
            offset += read;
        }
        return true;
    }

    private static class WsFrame {
        final int opcode;
        final byte[] payload;

        WsFrame(int opcode, byte[] payload) {
            this.opcode = opcode;
            this.payload = payload;
        }
    }

    public static class ClientConnection {
        private final Socket socket;
        private final OutputStream out;
        private final Runnable onWriteError;
        private final Object sendLock = new Object();
        private final ConcurrentLinkedQueue<byte[]> controlQueue = new ConcurrentLinkedQueue<>();
        private byte[] pendingLatestFrame = null;
        private volatile boolean closed = false;

        ClientConnection(Socket socket, OutputStream out, Runnable onWriteError) {
            this.socket = socket;
            this.out = out;
            this.onWriteError = onWriteError;
        }

        public boolean sendText(String text) {
            return enqueueLatestFrame(encodeFrame(0x1, text.getBytes(StandardCharsets.UTF_8)));
        }

        boolean isClosed() {
            return closed || socket.isClosed();
        }

        boolean enqueueLatestFrame(byte[] encodedFrame) {
            if (closed) return false;
            synchronized (sendLock) {
                pendingLatestFrame = encodedFrame;
                sendLock.notifyAll();
            }
            return true;
        }

        void enqueueControlFrame(byte[] encodedFrame) {
            if (closed) return;
            controlQueue.add(encodedFrame);
            synchronized (sendLock) {
                sendLock.notifyAll();
            }
        }

        void runSenderLoop() {
            try {
                while (!closed && !socket.isClosed()) {
                    byte[] frameToSend = controlQueue.poll();
                    if (frameToSend == null) {
                        synchronized (sendLock) {
                            while (!closed && controlQueue.isEmpty() && pendingLatestFrame == null) {
                                sendLock.wait(5000);
                            }
                            if (closed) break;
                            frameToSend = controlQueue.poll();
                            if (frameToSend == null) {
                                frameToSend = pendingLatestFrame;
                                pendingLatestFrame = null;
                            }
                        }
                    }
                    if (frameToSend != null) {
                        out.write(frameToSend);
                        out.flush();
                    }
                }
            } catch (Exception e) {
                close();
                if (onWriteError != null) {
                    onWriteError.run();
                }
            }
        }

        static byte[] encodeFrame(int opcode, byte[] payload) {
            ByteArrayOutputStream frame = new ByteArrayOutputStream(payload.length + 10);
            frame.write(0x80 | (opcode & 0x0F));
            if (payload.length <= 125) {
                frame.write(payload.length);
            } else if (payload.length <= 65535) {
                frame.write(126);
                frame.write((payload.length >> 8) & 0xFF);
                frame.write(payload.length & 0xFF);
            } else {
                frame.write(127);
                long len = payload.length;
                for (int i = 7; i >= 0; i--) {
                    frame.write((int) ((len >> (8 * i)) & 0xFF));
                }
            }
            frame.write(payload, 0, payload.length);
            return frame.toByteArray();
        }

        void close() {
            closed = true;
            synchronized (sendLock) {
                pendingLatestFrame = null;
                sendLock.notifyAll();
            }
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }
}
