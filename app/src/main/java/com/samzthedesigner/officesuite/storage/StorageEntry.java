package com.samzthedesigner.officesuite.storage;

import android.net.Uri;

public final class StorageEntry {
    private final String name;
    private final Uri uri;
    private final String mimeType;
    private final boolean directory;
    private final long size;
    private final long modified;

    public StorageEntry(String name, Uri uri, String mimeType, boolean directory,
                        long size, long modified) {
        this.name = name;
        this.uri = uri;
        this.mimeType = mimeType;
        this.directory = directory;
        this.size = size;
        this.modified = modified;
    }

    public String getName() { return name; }
    public Uri getUri() { return uri; }
    public String getMimeType() { return mimeType; }
    public boolean isDirectory() { return directory; }
    public long getSize() { return size; }
    public long getModified() { return modified; }
}
