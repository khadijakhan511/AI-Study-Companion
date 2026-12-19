package model;

/** A file (PDF, Word, slides, notes, image...) a student keeps inside the app. */
public class StudyDocument {
    private final String documentId;
    private String displayName;
    private final String storedName;      // file name inside the account's documents folder
    private String subjectId;             // "" = general (no subject)
    private String category;
    private final long sizeBytes;
    private final String uploadedAt;      // yyyy-MM-dd HH:mm

    public StudyDocument(String documentId, String displayName, String storedName, String subjectId,
                         String category, long sizeBytes, String uploadedAt) {
        if (documentId == null || documentId.trim().isEmpty()) throw new IllegalArgumentException("Document id is required.");
        if (storedName == null || storedName.trim().isEmpty()) throw new IllegalArgumentException("Stored file name is required.");
        this.documentId = documentId.trim();
        setDisplayName(displayName);
        this.storedName = storedName.trim();
        this.subjectId = subjectId == null ? "" : subjectId.trim();
        this.category = category == null || category.trim().isEmpty() ? "Other" : category.trim();
        this.sizeBytes = Math.max(0, sizeBytes);
        this.uploadedAt = uploadedAt == null ? "" : uploadedAt;
    }

    public String getDocumentId() { return documentId; }

    public String getDisplayName() { return displayName; }

    public String getStoredName() { return storedName; }

    public String getSubjectId() { return subjectId; }

    public String getCategory() { return category; }

    public long getSizeBytes() { return sizeBytes; }

    public String getUploadedAt() { return uploadedAt; }

    public void setDisplayName(String name) {
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("File name cannot be blank.");
        this.displayName = name.trim();
    }

    public void setSubjectId(String subjectId) { this.subjectId = subjectId == null ? "" : subjectId.trim(); }

    public void setCategory(String category) {
        this.category = category == null || category.trim().isEmpty() ? "Other" : category.trim();
    }

    /** Lower-case extension without the dot ("pdf"), or "" when there is none. */
    public String getExtension() {
        int dot = displayName.lastIndexOf('.');
        return dot < 0 || dot == displayName.length() - 1 ? "" : displayName.substring(dot + 1).toLowerCase();
    }

    @Override
    public String toString() { return displayName; }
}
