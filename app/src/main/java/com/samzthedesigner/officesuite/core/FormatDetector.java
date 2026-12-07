package com.samzthedesigner.officesuite.core;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Offline signature-first format detection. ZIP-based office formats use the extension as a
 * secondary discriminator; a production adapter must inspect ZIP entries before opening them. */
public final class FormatDetector {
    private FormatDetector() { }

    public static DocumentFormat detect(String name, byte[] header) {
        if (header != null) {
            if (starts(header, "%PDF-")) return DocumentFormat.PDF;
            if (starts(header, new byte[]{'P','K',3,4}) || starts(header, new byte[]{'P','K',5,6}))
                return zipType(name);
            if (starts(header, new byte[]{(byte)0x89,'P','N','G',13,10,26,10})) return DocumentFormat.PNG;
            if (starts(header, new byte[]{(byte)0xff,(byte)0xd8,(byte)0xff})) return DocumentFormat.JPEG;
            if (starts(header, "GIF87a") || starts(header, "GIF89a")) return DocumentFormat.GIF;
            if (starts(header, "BM")) return DocumentFormat.BMP;
            if (starts(header, "II*\0") || starts(header, "MM\0*")) return DocumentFormat.TIFF;
            if (starts(header, "fLaC")) return DocumentFormat.FLAC;
            if (starts(header, "ID3")) return DocumentFormat.MP3;
            if (starts(header, "RIFF") && contains(header, "WEBP")) return DocumentFormat.WEBP;
            if (starts(header, "RIFF") && contains(header, "WAVE")) return DocumentFormat.WAV;
            if (starts(header, "RIFF") && contains(header, "AVI ")) return DocumentFormat.AVI;
            if (header.length >= 12 && ascii(header, 4, 4).equals("ftyp")) return DocumentFormat.MP4;
            if (header.length >= 2 && (header[0] & 255) == 255 && (header[1] & 224) == 224)
                return DocumentFormat.MP3;
        }
        return detectExtension(name);
    }

    public static DocumentFormat detectExtension(String name) {
        if (name == null) return DocumentFormat.UNKNOWN;
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length()-1) return DocumentFormat.UNKNOWN;
        switch (name.substring(dot+1).toLowerCase(Locale.ROOT)) {
            case "pdf": return DocumentFormat.PDF;
            case "doc": return DocumentFormat.DOC;
            case "docx": return DocumentFormat.DOCX;
            case "odt": return DocumentFormat.ODT;
            case "rtf": return DocumentFormat.RTF;
            case "txt": case "log": return DocumentFormat.TXT;
            case "xls": return DocumentFormat.XLS;
            case "xlsx": return DocumentFormat.XLSX;
            case "ods": return DocumentFormat.ODS;
            case "csv": return DocumentFormat.CSV;
            case "ppt": return DocumentFormat.PPT;
            case "pptx": return DocumentFormat.PPTX;
            case "odp": return DocumentFormat.ODP;
            case "html": case "htm": return DocumentFormat.HTML;
            case "mhtml": case "mht": return DocumentFormat.MHTML;
            case "epub": return DocumentFormat.EPUB;
            case "json": return DocumentFormat.JSON;
            case "xml": return DocumentFormat.XML;
            case "yaml": case "yml": return DocumentFormat.YAML;
            case "svg": return DocumentFormat.SVG;
            case "jpg": case "jpeg": return DocumentFormat.JPEG;
            case "png": return DocumentFormat.PNG;
            case "webp": return DocumentFormat.WEBP;
            case "bmp": return DocumentFormat.BMP;
            case "tif": case "tiff": return DocumentFormat.TIFF;
            case "gif": return DocumentFormat.GIF;
            case "zip": return DocumentFormat.ZIP;
            case "tar": return DocumentFormat.TAR;
            case "gz": case "gzip": return DocumentFormat.GZIP;
            case "7z": return DocumentFormat.SEVEN_ZIP;
            case "mp3": return DocumentFormat.MP3;
            case "wav": return DocumentFormat.WAV;
            case "aac": return DocumentFormat.AAC;
            case "flac": return DocumentFormat.FLAC;
            case "mp4": case "m4v": return DocumentFormat.MP4;
            case "mkv": return DocumentFormat.MKV;
            case "avi": return DocumentFormat.AVI;
            case "mov": return DocumentFormat.MOV;
            default: return DocumentFormat.UNKNOWN;
        }
    }

    private static DocumentFormat zipType(String name) {
        DocumentFormat f = detectExtension(name);
        switch (f) {
            case DOCX: case XLSX: case PPTX: case ODT: case ODS: case ODP: case EPUB: return f;
            default: return DocumentFormat.ZIP;
        }
    }
    private static boolean starts(byte[] b, String s) {
        return starts(b, s.getBytes(StandardCharsets.ISO_8859_1));
    }
    private static boolean starts(byte[] b, byte[] s) {
        if (b.length < s.length) return false;
        for (int i=0;i<s.length;i++) if (b[i] != s[i]) return false;
        return true;
    }
    private static boolean contains(byte[] b, String s) {
        return new String(b, StandardCharsets.ISO_8859_1).contains(s);
    }
    private static String ascii(byte[] b, int at, int len) {
        return new String(b, at, len, StandardCharsets.US_ASCII);
    }
}
