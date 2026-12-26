package org.springframework.samples.fitslot.instructor;

import org.springframework.http.HttpStatus;
import org.springframework.samples.fitslot.gym.GymService;
import org.springframework.samples.fitslot.gymowner.GymOwnerRepository;
import org.springframework.samples.fitslot.user.AuthoritiesService;
import org.springframework.samples.fitslot.user.User;
import org.springframework.samples.fitslot.user.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;

/** Creates instructors together with the account they sign in with. */
@Service
@RequiredArgsConstructor
public class InstructorAccountService {

    private final InstructorService instructorService;
    private final UserService userService;
    private final AuthoritiesService authoritiesService;
    private final GymService gymService;
    private final GymOwnerRepository gymOwnerRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public Instructor createInstructor(CreateInstructorRequest request) {
        if (!gymOwnerRepository.managesGym(userService.findCurrentUser().getId(), request.gymId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You can only add instructors to your own gym");
        }

        String username = request.username().trim();
        if (userService.existsUser(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This username is already taken");
        }

        User account = new User();
        account.setUsername(username);
        account.setPassword(passwordEncoder.encode(request.password()));
        account.setEmail(request.email().trim());
        account.setAuthority(authoritiesService.findByAuthority("INSTRUCTOR"));
        userService.saveUser(account);

        Instructor instructor = new Instructor();
        instructor.setFirstName(request.firstName().trim());
        instructor.setLastName(request.lastName().trim());
        instructor.setCity(request.city().trim());
        instructor.setGym(gymService.findGymById(request.gymId()));
        instructor.setUser(account);
        return instructorService.saveInstructor(instructor);
    }
}
