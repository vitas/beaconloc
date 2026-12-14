/*
 *
 *  Copyright (c) 2016 SameBits UG. All rights reserved.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

package com.samebits.beacon.locator.action;

import android.content.Context;
import android.util.Log;

import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.model.NotificationAction;
import com.samebits.beacon.locator.util.Constants;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.Locale;

/**
 * Created by vitas on 04/03/16.
 */
public class UrlAction extends NoneAction {

    private static final int TIMEOUT_MS = 15000;

    public UrlAction(String param, NotificationAction notification) {
        super(param, notification);
    }

    @Override
    public String execute(Context context) {
        if (isParamEmpty()) {
            return super.execute(context);
        }
        String trimmedUrl = param.trim();
        if (!isHttpUrl(trimmedUrl)) {
            return context.getString(R.string.action_urlaction_error);
        }
        try {
            new URL(trimmedUrl);
        } catch (MalformedURLException e) {
            return context.getString(R.string.action_urlaction_error);
        }
        new CallUrl(trimmedUrl).start();
        return super.execute(context);
    }

    static boolean isHttpUrl(String url) {
        String lower = url.trim().toLowerCase(Locale.ROOT);
        return lower.startsWith("http://") || lower.startsWith("https://");
    }

    private static class CallUrl extends Thread {

        final String url;

        CallUrl(String url) {
            this.url = url.trim();
        }

        @Override
        public void run() {
            HttpURLConnection urlConnection = null;
            try {
                urlConnection = (HttpURLConnection) new URL(url).openConnection();
                urlConnection.setConnectTimeout(TIMEOUT_MS);
                urlConnection.setReadTimeout(TIMEOUT_MS);
                int code = urlConnection.getResponseCode();
                if (code >= 400) {
                    Log.w(Constants.TAG, "UrlAction: " + url + " responded with HTTP " + code);
                    return;
                }
                try (InputStream ignored = new BufferedInputStream(urlConnection.getInputStream())) {
                    // Drain/open stream to ensure request completion.
                }
            } catch (IOException e) {
                Log.w(Constants.TAG, "UrlAction: failed to call " + url, e);
            } finally {
                if (urlConnection != null) {
                    urlConnection.disconnect();
                }
            }
        }
    }

    @Override
    public boolean isParamRequired() {
        return true;
    }

    @Override
    public String toString() {
        return "UrlAction, url: " + param;
    }
}
