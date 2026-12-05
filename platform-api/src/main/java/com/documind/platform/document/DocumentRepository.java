package com.documind.platform.document;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Data access for documents. */
public interface DocumentRepository extends JpaRepository<Document, UUID> {

    /** Documents of one tenant that the given user may read. */
    @Query("""
            select d from Document d
            where d.tenantId = :tenantId
              and (:admin = true
                   or d.ownerId = :userId
                   or d.visibility = com.documind.platform.document.Visibility.TENANT
                   or exists (select 1 from Document other join other.grants g
                              where other.id = d.id and g.userId = :userId))
            """)
    Page<Document> findVisible(@Param("tenantId") UUID tenantId,
                               @Param("userId") UUID userId,
                               @Param("admin") boolean admin,
                               Pageable pageable);
}
