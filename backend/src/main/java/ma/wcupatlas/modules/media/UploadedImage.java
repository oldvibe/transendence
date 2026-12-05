package ma.wcupatlas.modules.media;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "uploaded_images")
public class UploadedImage {
    @Id
    private UUID id;
    @Column(name = "content_type", nullable = false, length = 32)
    private String contentType;
    @Column(nullable = false, columnDefinition = "bytea")
    private byte[] content;
    @Column(name = "owner_type", nullable = false, length = 32)
    private String ownerType;
    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;
    @Column(name = "user_id")
    private UUID userId;

    protected UploadedImage() {}
    public UploadedImage(UUID id, String contentType, byte[] content, String ownerType, UUID ownerId) {
        this.id = id;
        this.contentType = contentType;
        this.content = content;
        this.ownerType = ownerType;
        this.ownerId = ownerId;
        this.userId = "avatar".equals(ownerType) ? ownerId : null;
    }
    public UUID getId() { return id; }
    public String getContentType() { return contentType; }
    public byte[] getContent() { return content; }
}
