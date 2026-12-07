package com.samzthedesigner.officesuite.core;

import org.junit.Test;
import static org.junit.Assert.*;

public class FormatDetectorTest {
    @Test public void recognisesPdfBySignatureEvenWhenExtensionIsWrong() {
        assertEquals(DocumentFormat.PDF,
                FormatDetector.detect("notes.txt", "%PDF-1.7".getBytes()));
    }

    @Test public void recognisesCommonImageSignatures() {
        assertEquals(DocumentFormat.PNG, FormatDetector.detect("wrong.bin",
                new byte[]{(byte)0x89,'P','N','G',13,10,26,10}));
        assertEquals(DocumentFormat.JPEG, FormatDetector.detect("image.data",
                new byte[]{(byte)0xff,(byte)0xd8,(byte)0xff,0}));
        assertEquals(DocumentFormat.GIF, FormatDetector.detect("image.bin", "GIF89a".getBytes()));
    }

    @Test public void distinguishesZipBasedOfficeExtensions() {
        byte[] zip = new byte[]{'P','K',3,4,0,0};
        assertEquals(DocumentFormat.DOCX, FormatDetector.detect("report.docx", zip));
        assertEquals(DocumentFormat.XLSX, FormatDetector.detect("sheet.xlsx", zip));
        assertEquals(DocumentFormat.ZIP, FormatDetector.detect("archive.zip", zip));
    }

    @Test public void recognisesExtensionsWithoutHeader() {
        assertEquals(DocumentFormat.ODT, FormatDetector.detect("draft.odt", null));
        assertEquals(DocumentFormat.SEVEN_ZIP, FormatDetector.detect("backup.7z", null));
        assertEquals(DocumentFormat.MKV, FormatDetector.detect("clip.mkv", null));
    }

    @Test public void rejectsUnknownAndExtensionlessNames() {
        assertEquals(DocumentFormat.UNKNOWN, FormatDetector.detect("file", null));
        assertEquals(DocumentFormat.UNKNOWN, FormatDetector.detect(null, null));
    }
}
