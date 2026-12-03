package ch.bbzw.m324.grade_compass.grade;

import ch.bbzw.m324.grade_compass.subject.Subject;
import ch.bbzw.m324.grade_compass.subject.SubjectRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class GradeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GradeRepository gradeRepository;

    @Autowired
    private SubjectRepository subjectRepository;

    @Test
    void createThenList_showsCreatedGrade() throws Exception {
        long subjectId = subjectRepository.save(new Subject("Mathe")).getId();

        createGrade(subjectId, 5.5)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber());

        mockMvc.perform(get("/api/grades"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].subjectId").value(subjectId))
                .andExpect(jsonPath("$[0].value").value(5.5));
    }

    @Test
    void create_valueOutsideRange_returns400AndStoresNothing() throws Exception {
        long subjectId = subjectRepository.save(new Subject("Mathe")).getId();

        createGrade(subjectId, 7.0).andExpect(status().isBadRequest());

        assertThat(gradeRepository.count()).isZero();
    }

    @Test
    void create_storesRoundedGrade() throws Exception {
        long subjectId = subjectRepository.save(new Subject("Mathe")).getId();

        createGrade(subjectId, 5.678)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.value").value(5.68));

        assertThat(gradeRepository.findAll()).extracting(Grade::getValue).containsExactly(5.68);
    }

    @Test
    void create_unknownSubject_currentlyStoresGradeWithoutExistingSubject() throws Exception {
        long missingSubjectId = 999L;
        assertThat(subjectRepository.existsById(missingSubjectId)).isFalse();

        createGrade(missingSubjectId, 5.5)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subjectId").value(missingSubjectId));

        assertThat(gradeRepository.findAll()).extracting(Grade::getSubjectId).containsExactly(missingSubjectId);
    }

    private ResultActions createGrade(long subjectId, double value) throws Exception {
        return mockMvc.perform(post("/api/grades")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"subjectId": %d, "value": %s}
                        """.formatted(subjectId, value)));
    }
}
