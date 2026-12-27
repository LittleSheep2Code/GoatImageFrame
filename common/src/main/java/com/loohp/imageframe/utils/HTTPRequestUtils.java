/*
 * This file is part of ImageFrame.
 *
 * Copyright (C) 2026. LoohpJames <jamesloohp@gmail.com>
 * Copyright (C) 2026. Contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package com.loohp.imageframe.utils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;

public class HTTPRequestUtils {

    private static final Gson GSON = new GsonBuilder().serializeNulls().create();

    public static URLConnection openConnection(String link) throws IOException {
        link = SolarNetworkUtils.resolveImageUrl(link);
        URLConnection connection = new URL(link).openConnection();
        connection.setUseCaches(false);
        connection.setDefaultUseCaches(false);
        connection.addRequestProperty("User-Agent", "Mozilla/5.0");
        connection.addRequestProperty("Cache-Control", "no-cache, no-store, must-revalidate");
        connection.addRequestProperty("Pragma", "no-cache");
        connection.setConnectTimeout(30000);
        connection.setReadTimeout(30000);
        return connection;
    }

    public static InputStream getInputStream(String link) throws IOException {
        return openConnection(link).getInputStream();
    }

    public static JsonObject getJsonResponse(String link) throws IOException {
        URLConnection connection = openConnection(link);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
            return GSON.fromJson(reader, JsonObject.class);
        }
    }

    public static byte[] download(String link, long sizeLimit) throws IOException {
        try (InputStream is = getInputStream(link)) {
            ByteArrayOutputStream baos = new SizeLimitedByteArrayOutputStream(sizeLimit);
            byte[] byteChunk = new byte[4096];
            int n;
            while ((n = is.read(byteChunk)) > 0) {
                baos.write(byteChunk, 0, n);
            }
            return baos.toByteArray();
        }
    }

    public static ContentInfo getContentInfo(String link) {
        try {
            URLConnection connection = openConnection(link);
            if (connection instanceof HttpURLConnection) {
                HttpURLConnection httpConnection = (HttpURLConnection) connection;
                httpConnection.setRequestMethod("HEAD");
                int responseCode = httpConnection.getResponseCode();
                if (responseCode >= 200 && responseCode < 300) {
                    return new ContentInfo(httpConnection.getContentLengthLong(), httpConnection.getContentType());
                }
                httpConnection.disconnect();
                // Some servers (including Solar Network's public file endpoint)
                // do not answer HEAD or reply with a redirect, so fall back to a
                // GET whose headers are read from the final response.
                URLConnection getConnection = openConnection(link);
                try {
                    try (InputStream inputStream = getConnection.getInputStream()) {
                        return new ContentInfo(getConnection.getContentLengthLong(), getConnection.getContentType());
                    }
                } finally {
                    if (getConnection instanceof HttpURLConnection) {
                        ((HttpURLConnection) getConnection).disconnect();
                    }
                }
            }
            return new ContentInfo(connection.getContentLengthLong(), connection.getContentType());
        } catch (IOException e) {
            return ContentInfo.EMPTY;
        }
    }

    public static long getContentSize(String link) {
        return getContentInfo(link).getLength();
    }

    public static String getContentType(String link) {
        return getContentInfo(link).getContentType();
    }

    public static class ContentInfo {

        private static final ContentInfo EMPTY = new ContentInfo(-1, "");

        private final long length;
        private final String contentType;

        public ContentInfo(long length, String contentType) {
            this.length = length;
            this.contentType = contentType;
        }

        public long getLength() {
            return length;
        }

        public String getContentType() {
            return contentType;
        }

    }

}
