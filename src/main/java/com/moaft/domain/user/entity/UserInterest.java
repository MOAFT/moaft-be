package com.moaft.domain.user.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "user_interest")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserInterest {
    @EmbeddedId
    private UserInterestId id;

    @MapsId("userId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    // user는 저장된 상태(id 있음)여야 한다
    public static UserInterest create(User user, Interest interest) {
        UserInterest userInterest = new UserInterest();
        userInterest.id = new UserInterestId(user.getId(), interest);
        userInterest.user = user;
        return userInterest;
    }
}
