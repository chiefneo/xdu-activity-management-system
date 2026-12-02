package com.xdu.activity.service;

import com.xdu.activity.common.BusinessException;
import com.xdu.activity.common.ErrorCode;
import com.xdu.activity.common.IdGenerator;
import com.xdu.activity.common.Result;
import com.xdu.activity.config.AppProperties;
import com.xdu.activity.entity.Activity;
import com.xdu.activity.entity.Attachment;
import com.xdu.activity.entity.Poster;
import com.xdu.activity.mapper.ActivityMapper;
import com.xdu.activity.mapper.AttachmentMapper;
import com.xdu.activity.mapper.PosterMapper;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class AttachmentService {

    public static final long MAX_FILE_SIZE = 10L * 1024 * 1024; // 10 MB

    private static final Map<String, Set<String>> ALLOWED_EXT_MIMES = Map.of(
            "pdf", Set.of("application/pdf"),
            "docx", Set.of("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/octet-stream"),
            "pptx", Set.of("application/vnd.openxmlformats-officedocument.presentationml.presentation", "application/octet-stream"),
            "png", Set.of("image/png"),
            "jpg", Set.of("image/jpeg"),
            "jpeg", Set.of("image/jpeg")
    );

    private final AttachmentMapper attachmentMapper;
    private final ActivityMapper activityMapper;
    private final PosterMapper posterMapper;
    private final AppProperties appProperties;
    private final IdGenerator idGenerator;

    public AttachmentService(AttachmentMapper attachmentMapper,
                             ActivityMapper activityMapper,
                             PosterMapper posterMapper,
                             AppProperties appProperties,
                             IdGenerator idGenerator) {
        this.attachmentMapper = attachmentMapper;
        this.activityMapper = activityMapper;
        this.posterMapper = posterMapper;
        this.appProperties = appProperties;
        this.idGenerator = idGenerator;
    }

    @Transactional
    public Attachment upload(Long activityId, MultipartFile file) {
        Activity activity = activityMapper.findById(activityId);
        if (activity == null || activity.isDeletedFlag()) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "活动不存在或已被删除");
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_ATTACHMENT, "上传文件不能为空");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(ErrorCode.INVALID_ATTACHMENT, "单个附件大小不能超过 10 MB");
        }

        String originalName = sanitizeOriginalFilename(file.getOriginalFilename());
        String ext = extractExtension(originalName);
        String contentType = file.getContentType() == null ? "application/octet-stream" : file.getContentType().toLowerCase(Locale.ROOT);
        validateWhitelist(ext, contentType);

        String storageKey = idGenerator.nextSecureCode("att_", 16) + "." + ext;
        Path rootDir = resolveUploadRoot();
        Path target = rootDir.resolve(storageKey).normalize();
        if (!target.startsWith(rootDir)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "非法存储路径");
        }

        try {
            Files.createDirectories(rootDir);
            file.transferTo(target);
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "附件保存失败，请稍后重试");
        }

        Attachment attachment = new Attachment();
        attachment.setId(idGenerator.nextId());
        attachment.setActivityId(activityId);
        attachment.setOriginalName(originalName);
        attachment.setStorageKey(storageKey);
        attachment.setMimeType(canonicalMime(ext));
        attachment.setFileSize(file.getSize());
        attachment.setUploadedAt(LocalDateTime.now(Result.SCHOOL_ZONE));
        attachmentMapper.insert(attachment);
        return attachment;
    }

    public List<Attachment> listByActivity(Long activityId) {
        return attachmentMapper.listByActivityId(activityId);
    }

    @Transactional
    public void deleteForAdmin(Long activityId, Long attachmentId) {
        int rows = attachmentMapper.deleteByIdAndActivityId(attachmentId, activityId);
        if (rows == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "附件不存在");
        }
    }

    /**
     * 参与人公开下载：必须提供有效 publicCode，且附件所属活动未删除、宣传页未撤销且在有效期内。
     */
    public DownloadPayload loadForPublicDownload(Long attachmentId, String publicCode) {
        if (publicCode == null || publicCode.isBlank()) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "缺少有效的宣传页访问标识");
        }
        Poster poster = posterMapper.findByPublicCode(publicCode.trim());
        if (poster == null) {
            throw new BusinessException(ErrorCode.POSTER_OR_ACTIVITY_GONE, "宣传页不存在或已失效");
        }
        Activity activity = activityMapper.findById(poster.getActivityId());
        LocalDateTime now = LocalDateTime.now(Result.SCHOOL_ZONE);
        if (activity == null || activity.isDeletedFlag() || !poster.isActive(activity.getPosterVersion(), now)) {
            throw new BusinessException(ErrorCode.POSTER_OR_ACTIVITY_GONE, "活动已删除或宣传页已失效，禁止下载附件");
        }
        Attachment attachment = attachmentMapper.findById(attachmentId);
        if (attachment == null || !attachment.getActivityId().equals(activity.getId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "附件不存在");
        }
        return loadResource(attachment);
    }

    public DownloadPayload loadForAdminDownload(Long activityId, Long attachmentId) {
        Attachment attachment = attachmentMapper.findById(attachmentId);
        if (attachment == null || !attachment.getActivityId().equals(activityId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "附件不存在");
        }
        return loadResource(attachment);
    }

    private DownloadPayload loadResource(Attachment attachment) {
        Path rootDir = resolveUploadRoot();
        Path target = rootDir.resolve(attachment.getStorageKey()).normalize();
        if (!target.startsWith(rootDir) || !Files.exists(target)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "附件物理文件不存在或已被清理");
        }
        return new DownloadPayload(attachment, new FileSystemResource(target));
    }

    private Path resolveUploadRoot() {
        return Paths.get(appProperties.getUploadDir()).toAbsolutePath().normalize();
    }

    static void validateWhitelist(String ext, String contentType) {
        Set<String> allowedMimes = ALLOWED_EXT_MIMES.get(ext);
        if (allowedMimes == null) {
            throw new BusinessException(ErrorCode.INVALID_ATTACHMENT,
                    "不支持的文件格式（仅允许 PDF、DOCX、PPTX、PNG、JPG）");
        }
        if (!allowedMimes.contains(contentType)) {
            throw new BusinessException(ErrorCode.INVALID_ATTACHMENT,
                    "文件实际 MIME 类型与扩展名不匹配，已拒绝上传");
        }
    }

    static String extractExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            throw new BusinessException(ErrorCode.INVALID_ATTACHMENT, "附件缺少有效扩展名");
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    static String sanitizeOriginalFilename(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_ATTACHMENT, "文件名不能为空");
        }
        if (raw.contains("..")) {
            throw new BusinessException(ErrorCode.INVALID_ATTACHMENT, "文件名包含非法路径字符");
        }
        String base = raw.replace('\\', '/');
        int slash = base.lastIndexOf('/');
        String name = (slash >= 0 ? base.substring(slash + 1) : base).trim();
        if (name.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_ATTACHMENT, "文件名不能为空");
        }
        return name.length() > 200 ? name.substring(name.length() - 200) : name;
    }

    private String canonicalMime(String ext) {
        return switch (ext) {
            case "pdf" -> "application/pdf";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            case "png" -> "image/png";
            default -> "image/jpeg";
        };
    }

    public record DownloadPayload(Attachment attachment, Resource resource) {}
}