package com.xdu.activity.controller.admin;

import com.xdu.activity.common.Result;
import com.xdu.activity.entity.Attachment;
import com.xdu.activity.service.AttachmentService;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/admin/activities/{activityId}/attachments")
public class AdminAttachmentController {

    private final AttachmentService attachmentService;

    public AdminAttachmentController(AttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    @GetMapping
    public Result<List<Attachment>> list(@PathVariable Long activityId) {
        return Result.ok(attachmentService.listByActivity(activityId));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<Attachment> upload(@PathVariable Long activityId,
                                     @RequestParam("file") MultipartFile file) {
        return Result.ok("附件上传成功", attachmentService.upload(activityId, file));
    }

    @DeleteMapping("/{attachmentId}")
    public Result<Void> delete(@PathVariable Long activityId, @PathVariable Long attachmentId) {
        attachmentService.deleteForAdmin(activityId, attachmentId);
        return Result.ok("附件已移除", null);
    }

    @GetMapping("/{attachmentId}/download")
    public ResponseEntity<Resource> download(@PathVariable Long activityId, @PathVariable Long attachmentId) {
        AttachmentService.DownloadPayload payload = attachmentService.loadForAdminDownload(activityId, attachmentId);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(payload.attachment().getOriginalName(), StandardCharsets.UTF_8)
                .build());
        return ResponseEntity.ok()
                .headers(headers)
                .contentType(MediaType.parseMediaType(payload.attachment().getMimeType()))
                .body(payload.resource());
    }
}