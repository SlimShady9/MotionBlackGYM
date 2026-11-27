package com.epam.dto.response;

public record CreatedUserResponse(Integer userId, String userName, String password) {

    @Override
    public String toString() {
        return "CreatedUserResponse[userId=" + userId + ", userName=" + userName + ", password=[REDACTED]]";
    }
}
