package com.documind.platform.document;

import com.documind.platform.auth.CurrentUser;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** HTTP endpoints for documents. All of them require a valid token. */
@RestController
@RequestMapping("/api/v1/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    /** Returns 202 because ingestion will happen asynchronously. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    public DocumentResponse upload(@AuthenticationPrincipal Jwt jwt,
                                   @RequestParam("file") MultipartFile file,
                                   @RequestParam(defaultValue = "RESTRICTED") Visibility visibility) {
        return documentService.upload(CurrentUser.from(jwt), file, visibility);
    }

    @GetMapping
    public DocumentPage list(@AuthenticationPrincipal Jwt jwt,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "20") int size) {
        return documentService.list(CurrentUser.from(jwt), page, size);
    }

    @GetMapping("/{id}")
    public DocumentResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return documentService.get(CurrentUser.from(jwt), id);
    }

    @PutMapping("/{id}/access")
    public DocumentResponse changeAccess(@AuthenticationPrincipal Jwt jwt,
                                         @PathVariable UUID id,
                                         @Valid @RequestBody UpdateAccessRequest request) {
        return documentService.changeAccess(CurrentUser.from(jwt), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        documentService.delete(CurrentUser.from(jwt), id);
    }
}
