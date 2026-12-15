package com.epam.training.application.dto;
import com.epam.training.support.TestData;
import com.epam.training.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
class SensitiveDtoTest {
    @Test void authenticationRequestDoesNotLogPassword() { assertFalse(new AuthenticationRequest("John.Smith","secret-raw").toString().contains("secret-raw")); }
    @Test void credentialsDoNotLogHash() { assertFalse(new UserCredentials(1L,"John.Smith","secret-hash",true).toString().contains("secret-hash")); }
    @Test void profileCreationDoesNotLogInitialPassword() { assertFalse(new ProfileCreationResult<>(TestData.trainee(),"secret-initial").toString().contains("secret-initial")); }
    @Test void assignmentsDefensivelyCopyInput() { Set<String> input=new HashSet<>(Set.of("Jane.Smith")); var request=new TrainerAssignmentRequest(input); input.clear(); assertEquals(Set.of("Jane.Smith"),request.trainerUsernames()); assertThrows(UnsupportedOperationException.class,()->request.trainerUsernames().clear()); }
    @Test void nullAssignmentSetRejected() { assertThrows(ValidationException.class,()->new TrainerAssignmentRequest(null)); }
    @Test void nullAssignmentElementRetainedForServiceValidation() { Set<String> input=new HashSet<>(); input.add(null); assertEquals(input,new TrainerAssignmentRequest(input).trainerUsernames()); }
}
