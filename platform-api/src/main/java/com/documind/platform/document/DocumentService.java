package com.documind.platform.document;

import com.documind.platform.auth.CurrentUser;
import com.documind.platform.common.InvalidRequestException;
import com.documind.platform.common.ResourceNotFoundException;
import com.documind.platform.storage.FileStorage;
import com.documind.platform.user.UserRepository;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

/** Business logic for documents, including all permission checks. */
@Service
public class DocumentService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "docx", "txt", "md");

    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final FileStorage fileStorage;

    public DocumentService(DocumentRepository documentRepository,
                           UserRepository userRepository,
                           FileStorage fileStorage) {
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.fileStorage = fileStorage;
    }

    /** Validates the file, saves its metadata and stores its content. */
    @Transactional
    public DocumentResponse upload(CurrentUser user, MultipartFile file, Visibility visibility) {
        if (file.isEmpty()) {
            throw new InvalidRequestException("File is empty");
        }
        String filename = cleanFilename(file.getOriginalFilename());
        // The storage path never contains user input, which prevents path traversal
        String storagePath = user.tenantId() + "/" + UUID.randomUUID();

        Document document = documentRepository.saveAndFlush(
                new Document(user.tenantId(), user.userId(), filename, storagePath, visibility));
        try (InputStream content = file.getInputStream()) {
            fileStorage.store(storagePath, content);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not store file", e);
        }
        return DocumentResponse.from(document);
    }

    /** Lists readable documents, newest first. */
    @Transactional(readOnly = true)
    public DocumentPage list(CurrentUser user, int page, int size) {
        PageRequest pageable = PageRequest.of(
                Math.max(page, 0), Math.clamp(size, 1, 100), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Document> result = documentRepository.findVisible(
                user.tenantId(), user.userId(), user.admin(), pageable);
        return new DocumentPage(result.map(DocumentResponse::from).getContent(),
                result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public DocumentResponse get(CurrentUser user, UUID id) {
        return DocumentResponse.from(findReadable(user, id));
    }

    @Transactional
    public DocumentResponse changeAccess(CurrentUser user, UUID id, UpdateAccessRequest request) {
        Document document = findManageable(user, id);
        Set<UUID> userIds = request.userIds() == null ? Set.of() : request.userIds();
        if (!userIds.isEmpty()
                && userRepository.countByTenantIdAndIdIn(user.tenantId(), userIds) != userIds.size()) {
            throw new InvalidRequestException("Unknown user id");
        }
        document.changeAccess(request.visibility(), userIds);
        return DocumentResponse.from(document);
    }

    /**
     * Deletes metadata first and the file only after a successful commit,
     * so a failure can leave an unused file but never a record without its file.
     */
    @Transactional
    public void delete(CurrentUser user, UUID id) {
        Document document = findManageable(user, id);
        String storagePath = document.getStoragePath();
        documentRepository.delete(document);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                fileStorage.delete(storagePath);
            }
        });
    }

    /** Documents the user cannot read are reported as missing. */
    private Document findReadable(CurrentUser user, UUID id) {
        return documentRepository.findById(id)
                .filter(d -> d.isReadableBy(user))
                .orElseThrow(ResourceNotFoundException::new);
    }

    private Document findManageable(CurrentUser user, UUID id) {
        Document document = findReadable(user, id);
        if (!document.isManageableBy(user)) {
            throw new AccessDeniedException("Only the owner or an administrator may change this document");
        }
        return document;
    }

    /** Removes any directory part and checks length and file type. */
    private static String cleanFilename(String original) {
        String name = original == null ? "" : original.replaceAll(".*[/\\\\]", "").replaceAll("\\p{Cntrl}", "");
        if (name.isBlank() || name.length() > 255) {
            throw new InvalidRequestException("Invalid file name");
        }
        String extension = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        if (!name.contains(".") || !ALLOWED_EXTENSIONS.contains(extension)) {
            throw new InvalidRequestException("Supported file types: pdf, docx, txt, md");
        }
        return name;
    }
}
