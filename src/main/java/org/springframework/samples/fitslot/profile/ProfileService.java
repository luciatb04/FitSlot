package org.springframework.samples.fitslot.profile;

import java.util.List;

import org.springframework.samples.fitslot.gym.Gym;
import org.springframework.samples.fitslot.gymowner.GymOwnerRepository;
import org.springframework.samples.fitslot.instructor.Instructor;
import org.springframework.samples.fitslot.instructor.InstructorRepository;
import org.springframework.samples.fitslot.member.MemberRepository;
import org.springframework.samples.fitslot.model.Person;
import org.springframework.samples.fitslot.user.User;
import org.springframework.samples.fitslot.user.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserService userService;
    private final MemberRepository memberRepository;
    private final InstructorRepository instructorRepository;
    private final GymOwnerRepository gymOwnerRepository;

    @Transactional(readOnly = true)
    public ProfileResponse getCurrentProfile() {
        User user = userService.findCurrentUser();
        ProfileResponse account = new ProfileResponse(user.getUsername(),
                user.getAuthority().getAuthority(), user.getFullName(), user.getEmail(),
                null, null, null, null);

        return switch (account.role()) {
            case "MEMBER" -> memberRepository.findByUser_Id(user.getId())
                    .map(member -> new ProfileResponse(account.username(), account.role(),
                            fullName(member), member.getEmail(), member.getTelephone(),
                            member.getStatus().name(), null, null))
                    .orElse(account);
            case "INSTRUCTOR" -> instructorRepository.findInstructorByUser(user.getId())
                    .map(instructor -> new ProfileResponse(account.username(), account.role(),
                            fullName(instructor), account.email(), null, null,
                            instructor.getCity(), gymNames(instructor)))
                    .orElse(account);
            case "GYM_OWNER" -> gymOwnerRepository.findByUserId(user.getId())
                    .map(owner -> new ProfileResponse(account.username(), account.role(),
                            fullName(owner), account.email(), null, null, null,
                            owner.getGyms().stream().map(Gym::getName).sorted().toList()))
                    .orElse(account);
            default -> account;
        };
    }

    private static String fullName(Person person) {
        return person.getFirstName() + " " + person.getLastName();
    }

    private static List<String> gymNames(Instructor instructor) {
        return instructor.getGym() == null ? null : List.of(instructor.getGym().getName());
    }
}
