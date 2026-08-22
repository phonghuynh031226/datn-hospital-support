package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.GioiThieu;
import com.poly.hospital_support.repository.GioiThieuRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GioiThieuServiceImplTest {

    @Mock
    private GioiThieuRepository repository;

    @InjectMocks
    private GioiThieuServiceImpl service;

    @Test
    void getIntroductionDoesNotCreateDefaultDataWhenTableIsEmpty() {
        when(repository.findById(1)).thenReturn(Optional.empty());

        GioiThieu result = service.getIntroduction();

        assertNull(result);
        verify(repository, never()).save(any());
    }
}
