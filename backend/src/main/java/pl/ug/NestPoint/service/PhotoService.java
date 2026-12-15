package pl.ug.NestPoint.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import pl.ug.NestPoint.domain.Apartment;
import pl.ug.NestPoint.domain.Photo;
import pl.ug.NestPoint.domain.Review;
import pl.ug.NestPoint.repository.PhotoRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PhotoService {
    private final Cloudinary cloudinary;
    private final PhotoRepository photoRepository;

    @Value("${cloudinary.cloud-name:}")
    private String cloudinaryCloudName;

    @Value("${cloudinary.api-key:}")
    private String cloudinaryApiKey;

    @Value("${cloudinary.api-secret:}")
    private String cloudinaryApiSecret;

    @Value("${app.uploads-dir:uploads}")
    private String uploadsDir;

    @Value("${app.public-base-url:http://localhost:8080}")
    private String publicBaseUrl;

    private final long MAX_FILE_SIZE = 5 * 1024 * 1024; // 5 MB
    private final String[] ALLOWED_FILE_TYPES = {"image/jpeg", "image/png"};

    private boolean isCloudinaryConfigured() {
        return cloudinaryCloudName != null && !cloudinaryCloudName.isBlank()
                && cloudinaryApiKey != null && !cloudinaryApiKey.isBlank()
                && cloudinaryApiSecret != null && !cloudinaryApiSecret.isBlank();
    }

    public Photo uploadPhotoForApartment(Long apartmentId, MultipartFile file) throws IOException {
        validateFile(file);
        String filePath = storeFile("apartments/" + apartmentId, file);

        Photo photo = Photo.builder()
                .filePath(filePath)
                .fileSize(file.getSize())
                .fileType(file.getContentType())
                .apartment(Apartment.builder().id(apartmentId).build())
                .build();

        return photoRepository.save(photo);
    }

    public Photo uploadPhotoForReview(Long reviewId, MultipartFile file) throws IOException {
        validateFile(file);
        String filePath = storeFile("reviews/" + reviewId, file);

        Photo photo = Photo.builder()
                .filePath(filePath)
                .fileSize(file.getSize())
                .fileType(file.getContentType())
                .review(Review.builder().id(reviewId).build())
                .build();

        return photoRepository.save(photo);
    }

    private String storeFile(String folder, MultipartFile file) throws IOException {
        if (isCloudinaryConfigured()) {
            Map uploadResult = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
                    "folder", folder
            ));
            return uploadResult.get("secure_url").toString();
        }

        // Local filesystem fallback when Cloudinary credentials are not configured
        String extension = "image/png".equals(file.getContentType()) ? ".png" : ".jpg";
        String filename = UUID.randomUUID() + extension;
        Path uploadRoot = Paths.get(uploadsDir).toAbsolutePath().normalize();
        Path targetDir = uploadRoot.resolve(folder).normalize();
        if (!targetDir.startsWith(uploadRoot)) {
            throw new IllegalArgumentException("Invalid upload directory");
        }
        Files.createDirectories(targetDir);
        Path targetFile = targetDir.resolve(filename);
        Files.write(targetFile, file.getBytes());

        String baseUrl = publicBaseUrl.endsWith("/")
                ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
                : publicBaseUrl;
        return baseUrl + "/uploads/" + folder + "/" + filename;
    }

    private void validateFile(MultipartFile file) {
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("File size exceeds the limit of 5 MB.");
        }

        String contentType = file.getContentType();
        boolean isValidType = false;
        for (String allowedType : ALLOWED_FILE_TYPES) {
            if (allowedType.equals(contentType)) {
                isValidType = true;
                break;
            }
        }

        if (!isValidType) {
            throw new IllegalArgumentException("Invalid file type. Only JPEG and PNG are allowed.");
        }
    }

    public Photo getPhoto(Long photoId) {
        return photoRepository.findById(photoId)
                .orElseThrow(() -> new RuntimeException("Photo not found"));
    }

    public void deletePhoto(Long photoId) {
        Photo photo = getPhoto(photoId);
        photoRepository.delete(photo);

        String filePath = photo.getFilePath();
        if (filePath == null || filePath.isBlank()) {
            return;
        }

        try {
            int localMarker = filePath.indexOf("/uploads/");
            if (localMarker >= 0) {
                String relativePath = filePath.substring(localMarker + "/uploads/".length());
                Path uploadRoot = Paths.get(uploadsDir).toAbsolutePath().normalize();
                Path targetFile = uploadRoot.resolve(relativePath).normalize();
                if (targetFile.startsWith(uploadRoot)) {
                    Files.deleteIfExists(targetFile);
                }
                return;
            }

            if (isCloudinaryConfigured()) {
                int uploadPos = filePath.indexOf("/upload/");
                if (uploadPos > 0) {
                    String afterUpload = filePath.substring(uploadPos + 8);
                    if (afterUpload.startsWith("v")) {
                        afterUpload = afterUpload.substring(afterUpload.indexOf("/") + 1);
                    }
                    String publicId = afterUpload.substring(0, afterUpload.lastIndexOf("."));
                    cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to delete photo", e);
        }
    }

    public List<Photo> getPhotosForApartment(Long apartmentId) {
        return photoRepository.findByApartmentId(apartmentId);
    }

    public List<Photo> getPhotosForReview(Long reviewId) {
        return photoRepository.findByReviewId(reviewId);
    }
}
