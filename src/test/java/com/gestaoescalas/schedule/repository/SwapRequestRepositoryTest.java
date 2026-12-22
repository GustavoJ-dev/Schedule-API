
package com.gestaoescalas.schedule.repository;

import com.gestaoescalas.schedule.config.TestContainersConfiguration;
import com.gestaoescalas.schedule.entity.Shift;
import com.gestaoescalas.schedule.entity.SwapRequest;
import com.gestaoescalas.schedule.enums.SwapStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@Import(TestContainersConfiguration.class)
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class SwapRequestRepositoryTest {

    @Autowired
    private SwapRequestRepository swapRequestRepository;

    @Autowired
    private ShiftRepository shiftRepository;

    private Shift createAndSaveShift(){

        Shift shift = new Shift(
                1L,
                LocalDateTime.of(2026, 12, 21, 8, 0),
                LocalDateTime.of(2026, 12, 21, 12, 0)
        );

        return shiftRepository.saveAndFlush(shift);

    }

    @Test
    void shouldSaveSwapRequestSuccessfully() {

        Shift shift = createAndSaveShift();

        SwapRequest swapRequest = new SwapRequest(
                shift.getId(),
                10L,
                20L
        );


        SwapRequest savedRequest = swapRequestRepository.saveAndFlush(swapRequest);


        assertNotNull(savedRequest.getId());
        assertEquals(shift.getId(), savedRequest.getShiftId());
        assertEquals(10L, savedRequest.getRequesterEmployeeId());
        assertEquals(20L, savedRequest.getTargetEmployeeId());
        assertEquals(SwapStatus.PENDING, savedRequest.getStatus());
    }

    @Test
    void shouldSetTimestampsWhenSwapRequestIsCreated() {

        Shift shift = createAndSaveShift();

        SwapRequest swapRequest = new SwapRequest(
                shift.getId(),
                10L,
                20L
        );


        SwapRequest savedRequest = swapRequestRepository.saveAndFlush(swapRequest);


        assertNotNull(savedRequest.getCreatedAt());
        assertNotNull(savedRequest.getUpdatedAt());

        assertEquals(savedRequest.getCreatedAt(), savedRequest.getUpdatedAt());
    }


    @Test
    void shouldUpdateUpdatedAtWhenSwapRequestIsUpdated() {

        Shift shift = createAndSaveShift();

        SwapRequest swapRequest = new SwapRequest(
                shift.getId(),
                10L,
                20L
        );

        SwapRequest savedRequest = swapRequestRepository.saveAndFlush(swapRequest);

        LocalDateTime originalCreatedAt = savedRequest.getCreatedAt();
        LocalDateTime originalUpdatedAt = savedRequest.getUpdatedAt();


        savedRequest.setStatus(SwapStatus.APPROVED);

        SwapRequest updatedRequest = swapRequestRepository.saveAndFlush(savedRequest);


        assertEquals(SwapStatus.APPROVED, updatedRequest.getStatus());
        assertEquals(originalCreatedAt, updatedRequest.getCreatedAt());
        assertTrue(updatedRequest.getUpdatedAt().isAfter(originalUpdatedAt));
    }
}
