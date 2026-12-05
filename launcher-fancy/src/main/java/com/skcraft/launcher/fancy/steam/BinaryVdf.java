package com.skcraft.launcher.fancy.steam;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Pure reader and writer for Valve's binary VDF format (used by Steam's {@code shortcuts.vdf}).
 * Preserves entry ordering, key casing, and unknown field types losslessly on round-trip.
 */
public final class BinaryVdf {

    public static final byte TYPE_MAP = 0x00;
    public static final byte TYPE_STRING = 0x01;
    public static final byte TYPE_INT32 = 0x02;
    public static final byte TYPE_FLOAT = 0x03;
    public static final byte TYPE_POINTER = 0x04;
    public static final byte TYPE_WSTRING = 0x05;
    public static final byte TYPE_COLOR = 0x06;
    public static final byte TYPE_UINT64 = 0x07;
    public static final byte TYPE_END = 0x08;
    public static final byte TYPE_INT64 = 0x0A;

    private BinaryVdf() {
    }

    /** Parses a binary VDF buffer into its implicit root map. */
    public static VdfMap read(byte[] data) throws IOException {
        if (data == null) {
            throw new IllegalArgumentException("data must not be null");
        }
        Cursor cursor = new Cursor(data);
        return readMap(cursor, true);
    }

    /** Serializes a root map into binary VDF bytes, including its terminating {@code 0x08}. */
    public static byte[] write(VdfMap root) {
        if (root == null) {
            throw new IllegalArgumentException("root must not be null");
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writeMap(out, root);
        return out.toByteArray();
    }

    private static VdfMap readMap(Cursor c, boolean root) throws IOException {
        VdfMap map = new VdfMap();
        while (c.hasMore()) {
            byte type = c.readByte();
            if (type == TYPE_END) {
                return map;
            }
            String key = c.readCString();
            map.add(readEntry(c, type, key));
        }
        if (!root) {
            throw new IOException("Unexpected EOF inside binary VDF map");
        }
        return map;
    }

    private static VdfEntry readEntry(Cursor c, byte type, String key) throws IOException {
        switch (type) {
            case TYPE_MAP:
                return VdfEntry.map(key, readMap(c, false));
            case TYPE_STRING:
                return VdfEntry.string(key, c.readCString());
            case TYPE_INT32:
                return VdfEntry.int32(key, c.readInt32LE());
            case TYPE_FLOAT:
            case TYPE_POINTER:
            case TYPE_COLOR:
                return VdfEntry.raw(type, key, c.readBytes(4));
            case TYPE_WSTRING:
                return VdfEntry.raw(type, key, c.readWStringBytes());
            case TYPE_UINT64:
            case TYPE_INT64:
                return VdfEntry.raw(type, key, c.readBytes(8));
            default:
                throw new IOException("Unsupported binary VDF type: 0x"
                        + Integer.toHexString(type & 0xFF) + " for key '" + key + "'");
        }
    }

    private static void writeMap(ByteArrayOutputStream out, VdfMap map) {
        for (VdfEntry entry : map.entries()) {
            out.write(entry.getType());
            writeCString(out, entry.getKey());
            writeValue(out, entry);
        }
        out.write(TYPE_END);
    }

    private static void writeValue(ByteArrayOutputStream out, VdfEntry entry) {
        switch (entry.getType()) {
            case TYPE_MAP:
                writeMap(out, entry.asMap());
                break;
            case TYPE_STRING:
                writeCString(out, entry.asString());
                break;
            case TYPE_INT32:
                writeInt32LE(out, entry.asInt32());
                break;
            default:
                byte[] raw = entry.asRaw();
                out.write(raw, 0, raw.length);
                break;
        }
    }

    private static void writeCString(ByteArrayOutputStream out, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        out.write(bytes, 0, bytes.length);
        out.write(0);
    }

    private static void writeInt32LE(ByteArrayOutputStream out, int value) {
        out.write(value & 0xFF);
        out.write((value >>> 8) & 0xFF);
        out.write((value >>> 16) & 0xFF);
        out.write((value >>> 24) & 0xFF);
    }

    /** Ordered map of VDF entries preserving original key casing. */
    public static final class VdfMap {

        private final List<VdfEntry> entries = new ArrayList<>();

        public List<VdfEntry> entries() {
            return Collections.unmodifiableList(entries);
        }

        public void add(VdfEntry entry) {
            entries.add(entry);
        }

        /** Finds the first entry matching {@code key} case-insensitively, or null. */
        public VdfEntry findIgnoreCase(String key) {
            for (VdfEntry entry : entries) {
                if (entry.getKey().equalsIgnoreCase(key)) {
                    return entry;
                }
            }
            return null;
        }

        public String getStringIgnoreCase(String key) {
            VdfEntry entry = findIgnoreCase(key);
            return entry != null && entry.getType() == TYPE_STRING ? entry.asString() : null;
        }

        public Integer getIntIgnoreCase(String key) {
            VdfEntry entry = findIgnoreCase(key);
            return entry != null && entry.getType() == TYPE_INT32 ? entry.asInt32() : null;
        }

        public VdfMap getMapIgnoreCase(String key) {
            VdfEntry entry = findIgnoreCase(key);
            return entry != null && entry.getType() == TYPE_MAP ? entry.asMap() : null;
        }

        /** Updates an existing entry matching {@code key} (keeping its original casing), or appends a new one. */
        public void putOrReplaceIgnoreCase(VdfEntry replacement) {
            for (int i = 0; i < entries.size(); i++) {
                VdfEntry existing = entries.get(i);
                if (existing.getKey().equalsIgnoreCase(replacement.getKey())) {
                    entries.set(i, replacement.withKey(existing.getKey()));
                    return;
                }
            }
            entries.add(replacement);
        }

        /** Replaces all entries in this map with the given list. */
        public void replaceAll(List<VdfEntry> next) {
            entries.clear();
            entries.addAll(next);
        }
    }

    /** One typed key/value entry inside a {@link VdfMap}. */
    public static final class VdfEntry {

        private final byte type;
        private final String key;
        private final Object value;

        private VdfEntry(byte type, String key, Object value) {
            this.type = type;
            this.key = key;
            this.value = value;
        }

        public static VdfEntry map(String key, VdfMap map) {
            return new VdfEntry(TYPE_MAP, key, map);
        }

        public static VdfEntry string(String key, String value) {
            return new VdfEntry(TYPE_STRING, key, value == null ? "" : value);
        }

        public static VdfEntry int32(String key, int value) {
            return new VdfEntry(TYPE_INT32, key, value);
        }

        public static VdfEntry raw(byte type, String key, byte[] bytes) {
            return new VdfEntry(type, key, Arrays.copyOf(bytes, bytes.length));
        }

        public byte getType() { return type; }
        public String getKey() { return key; }
        public VdfMap asMap() { return (VdfMap) value; }
        public String asString() { return (String) value; }
        public int asInt32() { return (Integer) value; }

        public byte[] asRaw() {
            byte[] bytes = (byte[]) value;
            return Arrays.copyOf(bytes, bytes.length);
        }

        public VdfEntry withKey(String newKey) { return new VdfEntry(type, newKey, value); }
    }

    private static final class Cursor {

        private final byte[] data;
        private int pos;

        Cursor(byte[] data) {
            this.data = data;
        }

        boolean hasMore() {
            return pos < data.length;
        }

        byte readByte() throws IOException {
            if (pos >= data.length) {
                throw new IOException("Unexpected EOF in binary VDF at offset " + pos);
            }
            return data[pos++];
        }

        byte[] readBytes(int count) throws IOException {
            if (pos + count > data.length) {
                throw new IOException("Unexpected EOF reading " + count + " bytes at offset " + pos);
            }
            byte[] slice = Arrays.copyOfRange(data, pos, pos + count);
            pos += count;
            return slice;
        }

        int readInt32LE() throws IOException {
            byte[] b = readBytes(4);
            return (b[0] & 0xFF)
                    | ((b[1] & 0xFF) << 8)
                    | ((b[2] & 0xFF) << 16)
                    | ((b[3] & 0xFF) << 24);
        }

        String readCString() throws IOException {
            int start = pos;
            while (pos < data.length && data[pos] != 0) {
                pos++;
            }
            if (pos >= data.length) {
                throw new IOException("Unterminated string in binary VDF at offset " + start);
            }
            String s = new String(data, start, pos - start, StandardCharsets.UTF_8);
            pos++;
            return s;
        }

        byte[] readWStringBytes() throws IOException {
            int start = pos;
            while (pos + 1 < data.length) {
                boolean nul = data[pos] == 0 && data[pos + 1] == 0;
                pos += 2;
                if (nul) {
                    return Arrays.copyOfRange(data, start, pos);
                }
            }
            throw new IOException("Unterminated wide string in binary VDF at offset " + start);
        }
    }
}
