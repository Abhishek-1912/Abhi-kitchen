package com.abhikitchen.menu.api;

import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.integrations.ImageStorage;
import java.io.IOException;
import java.util.Arrays;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/admin/uploads")
class ImageUploadController {

    private static final long MAX_BYTES = 5L * 1024 * 1024;

    record Uploaded(String url) {
    }

    private final ImageStorage storage;

    ImageUploadController(ImageStorage storage) {
        this.storage = storage;
    }

    @PostMapping(value = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    Uploaded upload(@RequestPart("file") MultipartFile file) throws IOException {
        if (file.getSize() > MAX_BYTES) {
            throw new ApiException(HttpStatus.CONTENT_TOO_LARGE, "IMAGE_TOO_LARGE", "Pictures can be up to 5 MB");
        }
        byte[] content = file.getBytes();
        return new Uploaded(storage.store("menu/" + UUID.randomUUID() + "." + extension(content), content));
    }

    /** Decided from the file's first bytes. The name and type the browser sends are not trusted. */
    private static String extension(byte[] b) {
        if (starts(b, 0, 0xFF, 0xD8, 0xFF)) {
            return "jpg";
        }
        if (starts(b, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
            return "png";
        }
        if (starts(b, 0, 'R', 'I', 'F', 'F') && starts(b, 8, 'W', 'E', 'B', 'P')) {
            return "webp";
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_IMAGE", "Upload a JPEG, PNG or WebP image");
    }

    private static boolean starts(byte[] content, int from, int... expected) {
        if (content.length < from + expected.length) {
            return false;
        }
        byte[] wanted = new byte[expected.length];
        for (int i = 0; i < expected.length; i++) {
            wanted[i] = (byte) expected[i];
        }
        return Arrays.equals(content, from, from + expected.length, wanted, 0, wanted.length);
    }
}
