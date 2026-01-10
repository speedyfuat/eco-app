package com.ecochain.emissionfactor.service;

import com.ecochain.emissionfactor.document.EmissionFactor;
import com.ecochain.emissionfactor.repository.EmissionFactorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmissionFactorCacheServiceTest {

    @Mock
    private EmissionFactorRepository emissionFactorRepository;

    @InjectMocks
    private EmissionFactorCacheService emissionFactorCacheService;

    private EmissionFactor testFactor;
    private final String FACTOR_ID = UUID.randomUUID().toString();

    @BeforeEach
    void setUp() {
        testFactor = EmissionFactor.builder()
                .id(FACTOR_ID)
                .factorName("Test Factor")
                .isActive(true)
                .build();
    }

    @Test
    void findById_WhenExists_ReturnsFactor() {
        // Arrange
        when(emissionFactorRepository.findById(FACTOR_ID)).thenReturn(Optional.of(testFactor));

        // Act
        Optional<EmissionFactor> result = emissionFactorCacheService.findById(FACTOR_ID);

        // Assert
        assertTrue(result.isPresent());
        assertEquals(FACTOR_ID, result.get().getId());
        verify(emissionFactorRepository, times(1)).findById(FACTOR_ID);
    }

    @Test
    void findById_WhenNotExists_ReturnsEmpty() {
        // Arrange
        when(emissionFactorRepository.findById(FACTOR_ID)).thenReturn(Optional.empty());

        // Act
        Optional<EmissionFactor> result = emissionFactorCacheService.findById(FACTOR_ID);

        // Assert
        assertFalse(result.isPresent());
        verify(emissionFactorRepository, times(1)).findById(FACTOR_ID);
    }

    @Test
    void save_DelegatesToRepository() {
        // Arrange
        when(emissionFactorRepository.save(testFactor)).thenReturn(testFactor);

        // Act
        EmissionFactor result = emissionFactorCacheService.save(testFactor);

        // Assert
        assertNotNull(result);
        assertEquals(FACTOR_ID, result.getId());
        verify(emissionFactorRepository, times(1)).save(testFactor);
    }

    @Test
    void deleteById_DelegatesToRepository() {
        // Act
        emissionFactorCacheService.deleteById(FACTOR_ID);

        // Assert
        verify(emissionFactorRepository, times(1)).deleteById(FACTOR_ID);
    }

    @Test
    void update_DelegatesToRepository() {
        // Arrange
        when(emissionFactorRepository.save(testFactor)).thenReturn(testFactor);

        // Act
        EmissionFactor result = emissionFactorCacheService.update(testFactor);

        // Assert
        assertNotNull(result);
        assertEquals(FACTOR_ID, result.getId());
        verify(emissionFactorRepository, times(1)).save(testFactor);
    }
}
