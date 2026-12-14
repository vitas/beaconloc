package com.samebits.beacon.locator.action;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.pm.ApplicationInfo;

import androidx.test.core.app.ApplicationProvider;

import com.samebits.beacon.locator.R;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Regression tests for GitHub issue #27: action type "open url" not working.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class UrlActionTest {

    private final Context context = ApplicationProvider.getApplicationContext();

    @Test
    public void manifest_allowsCleartextHttpForLocalHomeAutomationUrls() {
        int flags = context.getApplicationInfo().flags;
        assertTrue("usesCleartextTraffic must be enabled so http:// URL actions work on Android 9+",
                (flags & ApplicationInfo.FLAG_USES_CLEARTEXT_TRAFFIC) != 0);
    }

    @Test
    public void urlWithoutHttpScheme_returnsErrorInsteadOfSilentlyDoingNothing() {
        String result = new UrlAction("192.168.1.10/json.htm?type=command", null).execute(context);
        assertEquals(context.getString(R.string.action_urlaction_error), result);
    }

    @Test
    public void unsupportedScheme_returnsError() {
        String result = new UrlAction("ftp://example.com/file", null).execute(context);
        assertEquals(context.getString(R.string.action_urlaction_error), result);
    }

    @Test
    public void httpUrlWithSurroundingWhitespace_executesGetRequest() throws Exception {
        CountDownLatch hit = new CountDownLatch(1);
        AtomicReference<String> requestLine = new AtomicReference<>();
        try (ServerSocket server = startSingleResponseServer(
                "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok",
                requestLine, hit)) {
            String url = "  http://127.0.0.1:" + server.getLocalPort() + "/webhook?state=enter  ";
            String result = new UrlAction(url, null).execute(context);

            assertNull("Valid whitespace-padded http URL must not return error", result);
            assertTrue("UrlAction should reach local HTTP server", hit.await(5, TimeUnit.SECONDS));
            assertEquals("GET /webhook?state=enter HTTP/1.1", requestLine.get());
        }
    }

    @Test
    public void http4xxResponse_isHandledGracefully() throws Exception {
        CountDownLatch hit = new CountDownLatch(1);
        AtomicReference<String> requestLine = new AtomicReference<>();
        try (ServerSocket server = startSingleResponseServer(
                "HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n",
                requestLine, hit)) {
            String url = "http://127.0.0.1:" + server.getLocalPort() + "/fail";
            String result = new UrlAction(url, null).execute(context);

            assertNull(result);
            assertTrue("UrlAction should complete HTTP request even on 404", hit.await(5, TimeUnit.SECONDS));
            assertEquals("GET /fail HTTP/1.1", requestLine.get());
        }
    }

    private static ServerSocket startSingleResponseServer(
            String rawHttpResponse,
            AtomicReference<String> requestLineOut,
            CountDownLatch done) throws IOException {
        ServerSocket server = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
        Thread worker = new Thread(() -> {
            try (Socket socket = server.accept();
                 BufferedReader in = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
                 OutputStream out = socket.getOutputStream()) {
                requestLineOut.set(in.readLine());
                out.write(rawHttpResponse.getBytes(StandardCharsets.US_ASCII));
                out.flush();
            } catch (IOException ignored) {
                // Socket closed during teardown.
            } finally {
                done.countDown();
            }
        });
        worker.setDaemon(true);
        worker.start();
        return server;
    }
}
