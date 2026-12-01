package ma.wcupatlas.shared.exception;

import java.util.UUID;

public class ResourceNotFoundException extends LocalizedApiException {
    private final String resource;
    private final UUID resourceId;

    public ResourceNotFoundException(String resource, UUID id) {
        super(LocalizedMessage.of("error.notFound.resource", resource, id));
        this.resource = resource;
        this.resourceId = id;
    }

    public ResourceNotFoundException(String message) {
        super(message);
        this.resource = null;
        this.resourceId = null;
    }

    public ResourceNotFoundException(LocalizedMessage message) {
        super(message);
        this.resource = null;
        this.resourceId = null;
    }

    public String getResource() { return resource; }
    public UUID getResourceId() { return resourceId; }
}
