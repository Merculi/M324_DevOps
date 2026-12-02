package ch.bbzw.m324.grade_compass.subject;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Verwaltet Schulfächer und prüft, ob ihre Namen eindeutig sind.
 */
@Service
public class SubjectService {

    private final SubjectRepository repository;

    /**
     * Erstellt den Service für das angegebene Repository.
     *
     * @param repository Datenzugriff für Schulfächer
     */
    public SubjectService(SubjectRepository repository) {
        this.repository = repository;
    }

    /**
     * Legt ein Fach mit bereinigtem Namen an.
     *
     * @param request gewünschter Fachname
     * @return das gespeicherte Fach
     * @throws ResponseStatusException bei einem bereits vergebenen Namen (409)
     */
    public SubjectResponse create(CreateSubjectRequest request) {
        String name = request.name().trim();
        if (repository.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Subject already exists: " + name);
        }
        return SubjectResponse.from(repository.save(new Subject(name)));
    }

    /**
     * Ruft die gespeicherten Schulfächer ab.
     *
     * @return alle Schulfächer als Antworten für die API
     */
    public List<SubjectResponse> findAll() {
        return repository.findAll().stream().map(SubjectResponse::from).toList();
    }

    /**
     * Ändert den Namen eines vorhandenen Fachs.
     *
     * @param id ID des Fachs
     * @param request neuer Fachname
     * @return das aktualisierte Fach
     * @throws ResponseStatusException bei unbekannter ID (404) oder einem bereits vergebenen Namen (409)
     */
    @Transactional
    public SubjectResponse update(Long id, CreateSubjectRequest request) {
        Subject subject = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Subject not found: " + id));
        String name = request.name().trim();
        if (repository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Subject already exists: " + name);
        }
        subject.setName(name);
        return SubjectResponse.from(repository.save(subject));
    }

    /**
     * Löscht das Fach mit der angegebenen ID.
     *
     * @param id ID des Fachs
     * @throws ResponseStatusException bei unbekannter ID (404)
     */
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Subject not found: " + id);
        }
        repository.deleteById(id);
    }
}
