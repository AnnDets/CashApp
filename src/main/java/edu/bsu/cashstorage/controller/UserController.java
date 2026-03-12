package edu.bsu.cashstorage.controller;

import edu.bsu.cashstorage.api.APIs;
import edu.bsu.cashstorage.dto.user.PatchUserDTO;
import edu.bsu.cashstorage.dto.user.UserDTO;
import edu.bsu.cashstorage.dto.user.UserRegistrationRequest;
import edu.bsu.cashstorage.entity.User;
import edu.bsu.cashstorage.mapper.UserMapper;
import edu.bsu.cashstorage.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(APIs.Server.API_V1_USERS)
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final UserMapper userMapper;

    @PostMapping(APIs.Server.AUTH_REGISTER)
    @ResponseStatus(HttpStatus.CREATED)
    public UserDTO register(@Valid @RequestBody UserRegistrationRequest request) {
        User registeredUser = userService.registerUser(request);
        return userMapper.toDTO(registeredUser);
    }

    @GetMapping(APIs.Server.USERS_PROFILE)
    public UserDTO getDetails() {
        User currentUser = userService.getCurrentUser();
        return userMapper.toDTO(currentUser);
    }

    @PatchMapping(APIs.Server.USERS_PROFILE)
    public UserDTO updateProfile(@RequestBody PatchUserDTO patchUserDTO) {
        User currentUser = userService.getCurrentUser();
        User updated = userMapper.toEntity(patchUserDTO);
        User updatedUser = userService.updateProfile(currentUser.getId(), updated);
        return userMapper.toDTO(updatedUser);
    }

    @DeleteMapping(APIs.Server.USERS_PROFILE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeAccount() {
        User currentUser = userService.getCurrentUser();
        userService.deleteAccount(currentUser.getId());
    }
}