package com.autolos.document.service;

import com.autolos.document.models.UploadDocumentRequest;
import com.autolos.document.models.UploadDocumentResponse;
import org.springframework.web.multipart.MultipartFile;

public interface DocumentUploadService {
    UploadDocumentResponse upload(UploadDocumentRequest request, MultipartFile file);

}
