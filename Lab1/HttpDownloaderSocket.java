import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class HttpDownloaderSocket {

    public static void main(String[] args) {
        if (args.length < 3) {
            System.out.println("Usage: java HttpDownloaderSocket <host> <path> <outputFile> [port]");
            System.out.println("Example: java HttpDownloaderSocket example.org / index.html");
            return;
        }

        String host = args[0];
        String path = args[1];
        String outputFile = args[2];
        int port = 80;

        try (Socket socket = new Socket()) {
            // Thiết lập timeout kết nối/đọc
            socket.connect(new InetSocketAddress(host, port), 5000);
            socket.setSoTimeout(10000);

            // Gửi HTTP GET (HTTP/1.1 yêu cầu Host)
            OutputStream out = socket.getOutputStream();
            String request = "GET " + path + " HTTP/1.1\r\n" +
                    "Host: " + host + "\r\n" +
                    "User-Agent: SocketLab/1.0\r\n" +
                    "Accept: */*\r\n" +
                    // Nhờ server trả về nội dung không nén để dễ ghi file
                    "Accept-Encoding: identity\r\n" +
                    "Connection: close\r\n\r\n";
            out.write(request.getBytes(StandardCharsets.US_ASCII));
            out.flush();

            // Đọc toàn bộ response vào byte[]
            InputStream in = socket.getInputStream();
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] tmp = new byte[8192];
            int n;
            while ((n = in.read(tmp)) != -1) {
                buffer.write(tmp, 0, n);
            }
            byte[] respBytes = buffer.toByteArray();

            // Tách header và body theo \r\n\r\n
            int headerEnd = indexOf(respBytes, "\r\n\r\n".getBytes(StandardCharsets.US_ASCII));
            if (headerEnd < 0) {
                throw new IOException("Invalid HTTP response: no header/body separator found");
            }
            byte[] headerBytes = Arrays.copyOfRange(respBytes, 0, headerEnd);
            byte[] bodyBytes = Arrays.copyOfRange(respBytes, headerEnd + 4, respBytes.length);

            String header = new String(headerBytes, StandardCharsets.ISO_8859_1);
            // In status line + một số header hữu ích
            String statusLine = header.split("\r\n", 2)[0];
            System.out.println(statusLine);
            Map<String, String> headers = parseHeaders(header);

            // Giải mã body: hỗ trợ Transfer-Encoding: chunked
            byte[] payload;
            String transferEncoding = headers.get("transfer-encoding");
            if (transferEncoding != null && transferEncoding.equalsIgnoreCase("chunked")) {
                payload = decodeChunked(bodyBytes);
            } else {
                // Nếu có Content-Length thì ưu tiên, không thì ghi toàn bộ phần bodyBytes
                payload = bodyBytes;
            }

            // Ghi ra file
            try (FileOutputStream fos = new FileOutputStream(outputFile)) {
                fos.write(payload);
            }
            System.out.println("Saved to: " + outputFile);

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Tìm vị trí subsequence (rất đơn giản, đủ dùng cho lab)
    private static int indexOf(byte[] data, byte[] pattern) {
        outer: for (int i = 0; i <= data.length - pattern.length; i++) {
            for (int j = 0; j < pattern.length; j++) {
                if (data[i + j] != pattern[j])
                    continue outer;
            }
            return i;
        }
        return -1;
    }

    private static Map<String, String> parseHeaders(String headerBlock) {
        Map<String, String> map = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        String[] lines = headerBlock.split("\r\n");
        for (int i = 1; i < lines.length; i++) { // bỏ qua status line
            int idx = lines[i].indexOf(':');
            if (idx > 0) {
                String k = lines[i].substring(0, idx).trim();
                String v = lines[i].substring(idx + 1).trim();
                map.put(k, v);
            }
        }
        return map;
    }

    // Giải mã HTTP/1.1 chunked
    // Thay thế toàn bộ hàm decodeChunked cũ bằng bản này
    private static byte[] decodeChunked(byte[] body) throws IOException {
        final byte[] CRLF = new byte[] { '\r', '\n' };
        int i = 0; // con trỏ đang đọc trong mảng body
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        while (true) {
            // 1) Đọc dòng kích thước (hex) đến CRLF
            int lineEnd = indexOfFrom(body, i, CRLF);
            if (lineEnd < 0)
                throw new IOException("Invalid chunked encoding: missing size line CRLF");
            String sizeLine = new String(body, i, lineEnd - i, java.nio.charset.StandardCharsets.US_ASCII);
            int semi = sizeLine.indexOf(';'); // có thể có ;extension
            String hex = (semi >= 0) ? sizeLine.substring(0, semi) : sizeLine;
            int size = Integer.parseInt(hex.trim(), 16);
            i = lineEnd + 2; // bỏ CRLF

            // 2) Kết thúc: size == 0 → bỏ các trailer headers đến dòng trống
            if (size == 0) {
                // Bỏ trailer (0 hoặc nhiều dòng), dừng khi gặp CRLF đơn (dòng trống)
                while (true) {
                    int trailerEnd = indexOfFrom(body, i, CRLF);
                    if (trailerEnd < 0)
                        break; // cho an toàn
                    if (trailerEnd == i) { // dòng trống
                        i += 2;
                        break;
                    }
                    i = trailerEnd + 2;
                }
                break;
            }

            // 3) Đọc đúng 'size' byte dữ liệu
            if (i + size > body.length) {
                throw new IOException(
                        "Chunk declares " + size + " bytes, but only " + (body.length - i) + " available");
            }
            out.write(body, i, size);
            i += size;

            // 4) Mỗi chunk kết thúc bằng CRLF
            if (i + 1 >= body.length || body[i] != '\r' || body[i + 1] != '\n') {
                throw new IOException("Invalid chunk delimiter (missing CRLF after chunk data)");
            }
            i += 2;
        }

        return out.toByteArray();
    }

    // Helper: tìm pattern kể từ vị trí start
    private static int indexOfFrom(byte[] data, int start, byte[] pattern) {
        outer: for (int idx = start; idx <= data.length - pattern.length; idx++) {
            for (int j = 0; j < pattern.length; j++) {
                if (data[idx + j] != pattern[j])
                    continue outer;
            }
            return idx;
        }
        return -1;
    }

}
