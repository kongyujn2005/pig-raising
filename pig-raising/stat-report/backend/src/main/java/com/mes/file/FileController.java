package com.mes.file;

import com.mes.common.BizException;
import com.mes.common.Result;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 文件上传：默认为本地存储；配置 mes.storage.mode=minio 后走 MinIO 对象存储
 */
@RestController
@RequestMapping("/file")
public class FileController {

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyyMM");

    @Value("${mes.storage.mode:local}")
    private String mode;

    @Value("${mes.storage.local-path:./uploads}")
    private String localPath;

    @Value("${mes.storage.minio.endpoint:http://127.0.0.1:9000}")
    private String endpoint;

    @Value("${mes.storage.minio.access-key:minioadmin}")
    private String accessKey;

    @Value("${mes.storage.minio.secret-key:minioadmin}")
    private String secretKey;

    @Value("${mes.storage.minio.bucket:mes-file}")
    private String bucket;

    @PostMapping("/upload")
    public Result<Map<String, String>> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择要上传的文件");
        }
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.')) : "";
        String month = LocalDate.now().format(MONTH);
        String fileName = UUID.randomUUID().toString().replace("-", "") + ext;

        Map<String, String> data = new LinkedHashMap<>();
        data.put("name", original);
        if ("minio".equalsIgnoreCase(mode)) {
            data.put("url", uploadToMinio(file, month, fileName));
        } else {
            data.put("url", saveToLocal(file, month, fileName));
        }
        return Result.ok("上传成功", data);
    }

    private String saveToLocal(MultipartFile file, String month, String fileName) {
        File dir = new File(localPath, month);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BizException("创建上传目录失败");
        }
        File dest = new File(dir, fileName);
        try {
            file.transferTo(dest);
        } catch (IOException e) {
            throw new BizException("文件保存失败：" + e.getMessage());
        }
        return "/uploads/" + month + "/" + fileName;
    }

    private String uploadToMinio(MultipartFile file, String month, String fileName) {
        try (InputStream in = file.getInputStream()) {
            MinioClient client = MinioClient.builder()
                    .endpoint(endpoint)
                    .credentials(accessKey, secretKey)
                    .build();
            if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
            String object = month + "/" + fileName;
            client.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(object)
                    .stream(in, file.getSize(), -1)
                    .contentType(file.getContentType())
                    .build());
            return endpoint + "/" + bucket + "/" + object;
        } catch (Exception e) {
            throw new BizException("MinIO 上传失败：" + e.getMessage());
        }
    }
}
