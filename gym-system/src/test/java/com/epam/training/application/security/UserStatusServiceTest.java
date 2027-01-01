package com.epam.training.application.security;


import com.epam.training.application.port.out.UserDao;
import com.epam.training.application.exception.ConflictException;
import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.application.dto.UserCredentials;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.anyBoolean;

@ExtendWith(MockitoExtension.class)
class UserStatusServiceTest {
    @Mock UserDao userDao;
    @InjectMocks UserStatusService service;
    private final String username="John.Smith";
    @Test void activateUpdatesByUserId() { when(userDao.selectByUsername(username)).thenReturn(Optional.of(new UserCredentials(1L,username,"hash",false))); when(userDao.updateActiveStatus(1L,true)).thenReturn(true); service.changeStatus(username,true); verify(userDao).updateActiveStatus(1L,true); }
    @Test void deactivateUpdatesByUserId() { when(userDao.selectByUsername(username)).thenReturn(Optional.of(new UserCredentials(1L,username,"hash",true))); when(userDao.updateActiveStatus(1L,false)).thenReturn(true); service.changeStatus(username,false); verify(userDao).updateActiveStatus(1L,false); }
    @Test void repeatedActivationRejected() { when(userDao.selectByUsername(username)).thenReturn(Optional.of(new UserCredentials(1L,username,"hash",true))); assertThrows(ConflictException.class,()->service.changeStatus(username,true)); }
    @Test void repeatedDeactivationRejected() { when(userDao.selectByUsername(username)).thenReturn(Optional.of(new UserCredentials(1L,username,"hash",false))); assertThrows(ConflictException.class,()->service.changeStatus(username,false)); }
    @Test void missingUserRejected() { when(userDao.selectByUsername(username)).thenReturn(Optional.empty()); assertThrows(ResourceNotFoundException.class,()->service.changeStatus(username,true)); verify(userDao,never()).updateActiveStatus(anyLong(),anyBoolean()); }

}
