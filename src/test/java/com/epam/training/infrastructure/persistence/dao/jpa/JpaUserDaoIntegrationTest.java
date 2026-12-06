package com.epam.training.infrastructure.persistence.dao.jpa;
import com.epam.training.application.port.out.UserDao;
import com.epam.training.support.AbstractJpaIntegrationTest;
import com.epam.training.support.fixture.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
class JpaUserDaoIntegrationTest extends AbstractJpaIntegrationTest {
    private UserDao users() { return context.getBean(UserDao.class); }
    @Test void globalUsernameLookupAndExclusion() {
        var trainer=trainerDao.create(TestDataFactory.createTrainer()); var trainee=traineeDao.create(TestDataFactory.createTrainee());
        assertTrue(users().existsByUsername(trainer.getUserName())); assertTrue(users().existsByUsername(trainee.getUserName()));
        assertFalse(users().existsByUsername("missing")); assertFalse(users().existsByUsernameAndUserIdNot(trainer.getUserName(),trainer.getUserId()));
        assertTrue(users().existsByUsernameAndUserIdNot(trainer.getUserName(),trainee.getUserId()));
        var found=users().selectByUsername(trainer.getUserName()).orElseThrow(); assertEquals(trainer.getUserId(),found.userId()); assertEquals(trainer.getPassword(),found.password());
        assertTrue(users().selectByUsername("missing").isEmpty());
    }
    @Test void updatePasswordAndStatusPersistWithoutOverwritingOtherFields() {
        var trainer=trainerDao.create(TestDataFactory.createTrainer());
        users().updatePassword(trainer.getUserId(),"new-hash");
        assertTrue(users().updateActiveStatus(trainer.getUserId(),false)); assertFalse(users().updateActiveStatus(trainer.getUserId(),false));
        var found=users().selectByUsername(trainer.getUserName()).orElseThrow(); assertEquals("new-hash",found.password()); assertFalse(found.active());
        assertTrue(users().updateActiveStatus(trainer.getUserId(),true)); assertFalse(users().updateActiveStatus(Long.MAX_VALUE,true));
        assertEquals(trainer.getFirstName(),trainerDao.select(trainer.getTrainerId()).orElseThrow().getFirstName());
    }
    @Test void databaseEnforcesUsernameUniquenessAcrossProfileTypes() {
        var trainer=trainerDao.create(TestDataFactory.createTrainer()); var trainee=TestDataFactory.createTrainee(); trainee.setUserName(trainer.getUserName());
        assertThrows(DataIntegrityViolationException.class,()->traineeDao.create(trainee));
        assertEquals(1L,jdbcTemplate.queryForObject("SELECT count(*) FROM users",Long.class));
    }
}
