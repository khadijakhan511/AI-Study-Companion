package model;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The student profile; owns the collection of subjects (composition). */
public class Student extends User {
    public static final int BIO_MAX = 300;

    private final List<Subject> subjects = new ArrayList<>();
    private String semester;
    private String programName;

    // additional personal information (all optional)
    private String phone = "";
    private String dateOfBirth = "";      // yyyy-MM-dd
    private String gender = "";
    private String address = "";
    private String city = "";
    private String institute = "";
    private String rollNumber = "";
    private String guardianName = "";
    private String guardianPhone = "";
    private String bio = "";

    public Student(String userId, String name, String email, String semester, String programName) {
        super(userId, name, email);
        setSemester(semester);
        setProgramName(programName);
    }

    public void addSubject(Subject subject) {
        if (subject == null) {
            throw new IllegalArgumentException("Subject cannot be null.");
        }
        if (findSubject(subject.getSubjectId()) == null) {
            subjects.add(subject);
        }
    }

    public boolean removeSubject(String subjectId) {
        return subjects.removeIf(s -> s.getSubjectId().equals(subjectId));
    }

    public Subject findSubject(String subjectId) {
        for (Subject s : subjects) {
            if (s.getSubjectId().equals(subjectId)) return s;
        }
        return null;
    }

    public List<Subject> getSubjects() { return Collections.unmodifiableList(subjects); }

    public String getSemester() { return semester; }

    public String getProgramName() { return programName; }

    public void setSemester(String semester) { this.semester = semester == null ? "" : semester.trim(); }

    public void setProgramName(String programName) { this.programName = programName == null ? "" : programName.trim(); }

    // ---------- additional personal information ----------

    public String getPhone() { return phone; }
    public String getDateOfBirth() { return dateOfBirth; }
    public String getGender() { return gender; }
    public String getAddress() { return address; }
    public String getCity() { return city; }
    public String getInstitute() { return institute; }
    public String getRollNumber() { return rollNumber; }
    public String getGuardianName() { return guardianName; }
    public String getGuardianPhone() { return guardianPhone; }
    public String getBio() { return bio; }

    public void setPhone(String value) { this.phone = checkPhone(value, "Phone number"); }

    public void setGuardianPhone(String value) { this.guardianPhone = checkPhone(value, "Guardian phone"); }

    /** Blank is allowed; otherwise a real, past date in yyyy-MM-dd form. */
    public void setDateOfBirth(String value) {
        String v = clean(value);
        if (!v.isEmpty()) {
            try {
                LocalDate d = LocalDate.parse(v);
                if (d.isAfter(LocalDate.now())) {
                    throw new IllegalArgumentException("Date of birth cannot be in the future.");
                }
                if (d.isBefore(LocalDate.of(1900, 1, 1))) {
                    throw new IllegalArgumentException("Please enter a valid date of birth.");
                }
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("Date of birth must look like 2004-05-21 (YYYY-MM-DD).");
            }
        }
        this.dateOfBirth = v;
    }

    public void setGender(String value) { this.gender = clean(value); }

    public void setAddress(String value) { this.address = clean(value); }

    public void setCity(String value) { this.city = clean(value); }

    public void setInstitute(String value) { this.institute = clean(value); }

    public void setRollNumber(String value) { this.rollNumber = clean(value); }

    public void setGuardianName(String value) { this.guardianName = clean(value); }

    public void setBio(String value) {
        String v = clean(value);
        if (v.length() > BIO_MAX) {
            throw new IllegalArgumentException("About me can have at most " + BIO_MAX + " characters.");
        }
        this.bio = v;
    }

    /** Copies only the additional personal details (not name, e-mail, subjects ...). */
    public void copyPersonalDetailsFrom(Student o) {
        if (o == null || o == this) return;
        this.phone = o.phone;
        this.dateOfBirth = o.dateOfBirth;
        this.gender = o.gender;
        this.address = o.address;
        this.city = o.city;
        this.institute = o.institute;
        this.rollNumber = o.rollNumber;
        this.guardianName = o.guardianName;
        this.guardianPhone = o.guardianPhone;
        this.bio = o.bio;
    }

    /** Copies name, e-mail, semester, program and all personal details (not subjects). */
    public void copyProfileFrom(Student o) {
        setName(o.getName());
        setEmail(o.getEmail());
        setSemester(o.getSemester());
        setProgramName(o.getProgramName());
        copyPersonalDetailsFrom(o);
    }

    private static String clean(String s) { return s == null ? "" : s.trim(); }

    private static String checkPhone(String value, String label) {
        String v = clean(value);
        if (v.isEmpty()) return v;
        if (!v.matches("[0-9+()\\-\\s]+")) {
            throw new IllegalArgumentException(label + " can only have digits, spaces, + - ( ).");
        }
        int digits = v.replaceAll("\\D", "").length();
        if (digits < 7 || digits > 15) {
            throw new IllegalArgumentException(label + " must have 7 to 15 digits.");
        }
        return v;
    }
}
