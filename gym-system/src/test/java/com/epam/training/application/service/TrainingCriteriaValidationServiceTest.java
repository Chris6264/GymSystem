package com.epam.training.application.service;
import com.epam.training.application.dto.TraineeTrainingCriteria;
import com.epam.training.application.dto.TrainerTrainingCriteria;
import com.epam.training.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
class TrainingCriteriaValidationServiceTest {
    private final LocalDate day=LocalDate.of(2026,12,1);
    @Test void optionalFiltersAllowed() { assertDoesNotThrow(()->TrainingCriteriaValidationService.validate(new TraineeTrainingCriteria(null,null,null,null))); assertDoesNotThrow(()->TrainingCriteriaValidationService.validate(new TrainerTrainingCriteria(null,null,null))); }
    @Test void equalDateBoundsAllowed() { assertDoesNotThrow(()->TrainingCriteriaValidationService.validate(new TraineeTrainingCriteria(day,day,"David",1L))); assertDoesNotThrow(()->TrainingCriteriaValidationService.validate(new TrainerTrainingCriteria(day,day,"John"))); }
    @Test void singleDateBoundAllowed() { assertDoesNotThrow(()->TrainingCriteriaValidationService.validate(new TraineeTrainingCriteria(day,null,null,null))); assertDoesNotThrow(()->TrainingCriteriaValidationService.validate(new TrainerTrainingCriteria(null,day,null))); }
    @Test void reversedDateBoundsRejected() { assertThrows(ValidationException.class,()->TrainingCriteriaValidationService.validate(new TraineeTrainingCriteria(day,day.minusDays(1),null,null))); assertThrows(ValidationException.class,()->TrainingCriteriaValidationService.validate(new TrainerTrainingCriteria(day,day.minusDays(1),null))); }
    @Test void blankNamesRejected() { assertThrows(ValidationException.class,()->TrainingCriteriaValidationService.validate(new TraineeTrainingCriteria(null,null," ",null))); assertThrows(ValidationException.class,()->TrainingCriteriaValidationService.validate(new TrainerTrainingCriteria(null,null," "))); }
    @Test void invalidTypeRejected() { assertThrows(ValidationException.class,()->TrainingCriteriaValidationService.validate(new TraineeTrainingCriteria(null,null,null,0L))); assertThrows(ValidationException.class,()->TrainingCriteriaValidationService.validate(new TraineeTrainingCriteria(null,null,null,-1L))); }
    @Test void nullCriteriaRejected() { assertThrows(ValidationException.class,()->TrainingCriteriaValidationService.validate((TraineeTrainingCriteria)null)); assertThrows(ValidationException.class,()->TrainingCriteriaValidationService.validate((TrainerTrainingCriteria)null)); }
}
