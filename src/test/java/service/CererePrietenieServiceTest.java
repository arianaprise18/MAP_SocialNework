package service;

import domain.CererePrietenie;
import domain.Prietenie;
import domain.StatusCerere;
import domain.Tuple;
import domain.Utilizator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import repository.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link CererePrietenieService} with mocked repositories (no database access).
 */
class CererePrietenieServiceTest {

    @Mock
    private Repository<Long, CererePrietenie> cerereRepo;

    @Mock
    private Repository<Long, Utilizator> utilizatorRepo;

    @Mock
    private Repository<Tuple<Long, Long>, Prietenie> prietenieRepo;

    private AutoCloseable mocks;
    private CererePrietenieService cerereService;

    private Utilizator user1;
    private Utilizator user2;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
        PrietenieService prietenieService = new PrietenieService(prietenieRepo, utilizatorRepo);
        cerereService = new CererePrietenieService(cerereRepo, utilizatorRepo, prietenieService);

        user1 = new Utilizator("ana.pop@gmail.com", "Ana", "Pop");
        user1.setId(1L);
        user2 = new Utilizator("mihai.ionescu@gmail.com", "Mihai", "Ionescu");
        user2.setId(2L);
    }

    @AfterEach
    void tearDown() throws Exception {
        mocks.close();
    }

    @Test
    void sendRequestToSelfThrowsException() {
        assertThrows(ServiceException.class, () -> cerereService.sendRequest(1L, 1L));
        verify(cerereRepo, never()).save(any(CererePrietenie.class));
    }

    @Test
    void sendDuplicatePendingRequestThrowsException() {
        when(utilizatorRepo.findOne(1L)).thenReturn(Optional.of(user1));
        when(utilizatorRepo.findOne(2L)).thenReturn(Optional.of(user2));
        when(prietenieRepo.findOne(any())).thenReturn(Optional.empty());

        CererePrietenie existing = new CererePrietenie(1L, 2L, StatusCerere.PENDING, LocalDateTime.now());
        existing.setId(10L);
        when(cerereRepo.findAll()).thenReturn(List.of(existing));

        assertThrows(ServiceException.class, () -> cerereService.sendRequest(1L, 2L));
        verify(cerereRepo, never()).save(any(CererePrietenie.class));
    }

    @Test
    void sendDuplicatePendingRequestReverseDirectionThrowsException() {
        when(utilizatorRepo.findOne(1L)).thenReturn(Optional.of(user1));
        when(utilizatorRepo.findOne(2L)).thenReturn(Optional.of(user2));
        when(prietenieRepo.findOne(any())).thenReturn(Optional.empty());

        CererePrietenie existing = new CererePrietenie(2L, 1L, StatusCerere.PENDING, LocalDateTime.now());
        existing.setId(11L);
        when(cerereRepo.findAll()).thenReturn(List.of(existing));

        assertThrows(ServiceException.class, () -> cerereService.sendRequest(1L, 2L));
        verify(cerereRepo, never()).save(any(CererePrietenie.class));
    }

    @Test
    void approveRequestSetsStatusApprovedAndSavesFriendship() {
        CererePrietenie pending = new CererePrietenie(1L, 2L, StatusCerere.PENDING, LocalDateTime.now());
        pending.setId(20L);

        when(cerereRepo.findOne(20L)).thenReturn(Optional.of(pending));
        when(utilizatorRepo.findOne(1L)).thenReturn(Optional.of(user1));
        when(utilizatorRepo.findOne(2L)).thenReturn(Optional.of(user2));
        when(prietenieRepo.findOne(any())).thenReturn(Optional.empty());
        when(prietenieRepo.save(any(Prietenie.class))).thenReturn(Optional.empty());
        when(cerereRepo.update(any(CererePrietenie.class))).thenReturn(Optional.empty());

        CererePrietenie updated = cerereService.respondToRequest(20L, 2L, StatusCerere.APPROVED);

        assertEquals(StatusCerere.APPROVED, updated.getStatus());
        verify(prietenieRepo).save(any(Prietenie.class));
        verify(cerereRepo).update(pending);
    }

    @Test
    void rejectRequestSetsStatusRejectedAndDoesNotSaveFriendship() {
        CererePrietenie pending = new CererePrietenie(1L, 2L, StatusCerere.PENDING, LocalDateTime.now());
        pending.setId(21L);

        when(cerereRepo.findOne(21L)).thenReturn(Optional.of(pending));
        when(cerereRepo.update(any(CererePrietenie.class))).thenReturn(Optional.empty());

        CererePrietenie updated = cerereService.respondToRequest(21L, 2L, StatusCerere.REJECTED);

        assertEquals(StatusCerere.REJECTED, updated.getStatus());
        verify(prietenieRepo, never()).save(any(Prietenie.class));
        verify(cerereRepo).update(pending);
    }

    @Test
    void respondByNonRecipientThrowsException() {
        CererePrietenie pending = new CererePrietenie(1L, 2L, StatusCerere.PENDING, LocalDateTime.now());
        pending.setId(22L);
        when(cerereRepo.findOne(22L)).thenReturn(Optional.of(pending));

        assertThrows(ServiceException.class,
                () -> cerereService.respondToRequest(22L, 1L, StatusCerere.APPROVED));
        verify(prietenieRepo, never()).save(any(Prietenie.class));
        verify(cerereRepo, never()).update(any(CererePrietenie.class));
    }
}