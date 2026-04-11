package com.pranav.incidentmanager.controller;

import com.pranav.incidentmanager.entity.User;
import com.pranav.incidentmanager.service.UserService;
import org.springframework.web.bind.annotation.*;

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
