package contracts;

import java.io.IOException;
import java.util.List;

import model.Assessment;
import model.Student;
import model.StudyPlan;

/** Storage contract: the application depends on this interface, not on a concrete file format. */
public interface FileRepository {
    void saveStudents(List<Student> students) throws IOException;

    List<Student> loadStudents() throws IOException;

    void saveAssessments(List<Assessment> assessments) throws IOException;

    List<Assessment> loadAssessments() throws IOException;

    void saveStudyPlans(List<StudyPlan> plans) throws IOException;

    List<StudyPlan> loadStudyPlans() throws IOException;
}
