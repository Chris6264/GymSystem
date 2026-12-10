package com.epam.training.application.service;


import com.epam.training.application.port.out.UserDao;
import com.epam.training.application.port.out.PasswordEncoder;

import com.epam.training.domain.model.Trainee;
import com.epam.training.support.TestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.anyString;

@ExtendWith(MockitoExtension.class)
class UserCredentialsServiceTest {
    @Mock UserDao userDao;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks UserCredentialsService service;
    @Test void generateReturnsRawButStoresEncoded() {
        Trainee user=TestData.trainee(); when(passwordEncoder.encode(anyString())).thenReturn("encoded-hash");
        String raw=service.generateCredentials(user);
        assertEquals("John.Smith",user.getUserName()); assertEquals(10,raw.length()); assertEquals("encoded-hash",user.getPassword());
        verify(passwordEncoder).encode(raw); assertNotEquals(raw,user.getPassword());
    }
    @Test void generateResolvesGlobalCollisions() {
        Trainee user=TestData.trainee(); when(userDao.existsByUsername("John.Smith")).thenReturn(true); when(userDao.existsByUsername("John.Smith1")).thenReturn(true);
        when(passwordEncoder.encode(anyString())).thenReturn("hash"); service.generateCredentials(user);
        assertEquals("John.Smith2",user.getUserName()); verify(userDao).existsByUsername("John.Smith2");
    }
    @Test void unchangedNamePreservesCredentials() {
        Trainee existing=TestData.trainee(), updated=TestData.trainee(); updated.setUserName(null); updated.setPassword(null);
        service.preserveCredentials(existing,updated); assertEquals(existing.getUserName(),updated.getUserName()); assertEquals(existing.getPassword(),updated.getPassword());
        verifyNoInteractions(userDao,passwordEncoder);
    }
    @Test void changedNameExcludesCurrentIdentity() {
        Trainee existing=TestData.trainee(),updated=TestData.trainee(); updated.setFirstName("Alex");
        service.preserveCredentials(existing,updated); assertEquals("Alex.Smith",updated.getUserName()); assertEquals(existing.getPassword(),updated.getPassword());
        verify(userDao).existsByUsernameAndUserIdNot("Alex.Smith",existing.getUserId()); verifyNoInteractions(passwordEncoder);
    }
    @Test void changedNameResolvesCollision() {
        Trainee existing=TestData.trainee(),updated=TestData.trainee(); updated.setLastName("Mendez");
        when(userDao.existsByUsernameAndUserIdNot("John.Mendez",existing.getUserId())).thenReturn(true);
        service.preserveCredentials(existing,updated); assertEquals("John.Mendez1",updated.getUserName()); assertEquals(existing.getPassword(),updated.getPassword());
    }

}
