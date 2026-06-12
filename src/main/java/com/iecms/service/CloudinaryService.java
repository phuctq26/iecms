package com.iecms.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CloudinaryService {

    private final Cloudinary cloudinary; // Tự động inject bean ở trên

    public String uploadFile(MultipartFile file, String folderName) throws IOException {
        if (file == null || file.isEmpty())
            return null;

        // 1. Kiểm tra dung lượng file (tối đa 5MB)
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new IllegalArgumentException("Dung lượng file vượt quá 5MB.");
        }

        // 2. Kiểm tra định dạng (chỉ nhận ảnh)
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("Định dạng file không hợp lệ. Chỉ chấp nhận ảnh.");
        }

        // 3. Thiết lập tùy chọn (lưu vào thư mục nào)
        Map<String, Object> options = ObjectUtils.asMap(
                "folder", folderName,
                "resource_type", "auto");

        // 4. Upload file bằng mảng byte và nhận kết quả trả về
        Map<?, ?> uploadResult = cloudinary.uploader().upload(file.getBytes(), options);

        // 5. Lấy đường dẫn HTTPS an toàn
        return (String) uploadResult.get("secure_url");
    }
}
