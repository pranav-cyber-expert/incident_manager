package com.pranav.identityservice.controller;

import com.pranav.identityservice.entity.User;
import com.pranav.identityservice.service.UserService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/{roleName}")
    public User createUser(@RequestBody User user,
                           @PathVariable String roleName) {
        return userService.createUser(user, roleName);
    }
}
