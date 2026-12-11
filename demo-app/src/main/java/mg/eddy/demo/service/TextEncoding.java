package mg.eddy.demo.service;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

public final class TextEncoding {

    private static final Charset WINDOWS_1252 = Charset.forName("windows-1252");

    private TextEncoding() {}

    // Repairs UTF-8 text that an older version read as Windows-1252.
    public static String repair(String value) {
        if (
            value == null ||
            !(
                value.contains("Ã") ||
                value.contains("Â") ||
                value.contains("â€") ||
                value.contains("âœ")
            )
        ) {
            return value;
        }
        try {
            ByteBuffer bytes = WINDOWS_1252.newEncoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .encode(java.nio.CharBuffer.wrap(value));
            return StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(bytes)
                .toString();
        } catch (CharacterCodingException e) {
            return value;
        }
    }
}
