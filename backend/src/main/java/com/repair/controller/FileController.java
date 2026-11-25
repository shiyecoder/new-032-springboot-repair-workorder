package com.repair.controller;

import com.repair.common.BizException;
import com.repair.common.LoginUser;
import com.repair.common.Result;
import com.repair.entity.SysFile;
import com.repair.mapper.SysFileMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 通用文件上传（需求文档 5.2 POST /api/file/upload）
 *
 * 落盘位置：项目根 uploads/yyyyMM/uuid.ext，数据库记相对路径 /uploads/yyyyMM/xxx.ext
 * 校验：扩展名白名单 + MIME 前缀 + 单文件 20MB，避免上传可执行文件。
 */
@RestController
@RequestMapping("/api/file")
public class FileController {

    private static final String[] ALLOW = {"jpg", "jpeg", "png", "webp", "gif"};

    @Value("${app.upload-path}")
    private String uploadPath;

    @Resource
    private SysFileMapper fileMapper;

    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file,
                                              @RequestParam(defaultValue = "common") String bizType) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "请选择要上传的文件");
        }
        String origin = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = origin.contains(".") ? origin.substring(origin.lastIndexOf('.') + 1).toLowerCase() : "";
        boolean allowed = false;
        for (String a : ALLOW) {
            if (a.equals(ext)) {
                allowed = true;
                break;
            }
        }
        if (!allowed) {
            throw new BizException(400, "只允许上传 jpg / png / webp / gif 图片");
        }
        String mime = file.getContentType();
        if (mime == null || !mime.startsWith("image/")) {
            throw new BizException(400, "文件类型校验失败，请上传图片");
        }

        String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        File dir = new File(uploadPath, month);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BizException(500, "上传目录创建失败");
        }
        String name = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        File dest = new File(dir, name);
        file.transferTo(dest);

        String relative = "/uploads/" + month + "/" + name;
        SysFile record = new SysFile();
        record.setBizType(bizType);
        record.setOriginName(origin);
        record.setStoragePath(relative);
        record.setFileSize(file.getSize());
        record.setMimeType(mime);
        record.setUploaderId(LoginUser.id());
        record.setCreateTime(LocalDateTime.now());
        fileMapper.insert(record);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("fileId", record.getId());
        r.put("url", relative);
        return Result.ok(r);
    }
}
