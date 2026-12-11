package com.example.group1_final_project.models;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;

import java.util.Objects;

public class UserData implements Parcelable {

    private String userId = "";
    private String name = "";
    private String displayName = "";
    private String email = "";
    private String profileUrl = "";
    private String username = "";
    private String bio = "";
    private String gender = "";
    private String location = "";
    private long birthday = -1;
    private long createdAt = System.currentTimeMillis();
    private long lastLogin = System.currentTimeMillis();

    public UserData() {
    }

    public UserData(
            String userId,
            String name,
            String email,
            String profileUrl,
            String username,
            long createdAt,
            long lastLogin) {
        this.userId = userId;
        this.name = name;
        this.displayName = name;
        this.email = email;
        this.profileUrl = profileUrl;
        this.username = username;
        this.createdAt = createdAt;
        this.lastLogin = lastLogin;
    }

    public String getUserId() { return userId; }
    public String getName() { return name; }
    public String getDisplayName() { return displayName; }
    public String getEmail() { return email; }
    public String getProfileUrl() { return profileUrl; }
    public String getUsername() { return username; }
    public String getBio() { return bio; }
    public String getGender() { return gender; }
    public String getLocation() { return location; }
    public long getBirthday() { return birthday; }
    public long getCreatedAt() { return createdAt; }
    public long getLastLogin() { return lastLogin; }

    public void setUserId(String userId) { this.userId = userId; }
    public void setName(String name) { this.name = name; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public void setEmail(String email) { this.email = email; }
    public void setProfileUrl(String profileUrl) { this.profileUrl = profileUrl; }
    public void setUsername(String username) { this.username = username; }
    public void setBio(String bio) { this.bio = bio; }
    public void setGender(String gender) { this.gender = gender; }
    public void setLocation(String location) { this.location = location; }
    public void setBirthday(long birthday) { this.birthday = birthday; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    public void setLastLogin(long lastLogin) { this.lastLogin = lastLogin; }

    protected UserData(Parcel in) {
        userId = in.readString();
        name = in.readString();
        displayName = in.readString();
        email = in.readString();
        profileUrl = in.readString();
        username = in.readString();
        bio = in.readString();
        gender = in.readString();
        location = in.readString();
        birthday = in.readLong();
        createdAt = in.readLong();
        lastLogin = in.readLong();
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(userId);
        dest.writeString(name);
        dest.writeString(displayName);
        dest.writeString(email);
        dest.writeString(profileUrl);
        dest.writeString(username);
        dest.writeString(bio);
        dest.writeString(gender);
        dest.writeString(location);
        dest.writeLong(birthday);
        dest.writeLong(createdAt);
        dest.writeLong(lastLogin);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public static final Creator<UserData> CREATOR = new Creator<UserData>() {
        @Override
        public UserData createFromParcel(Parcel in) {
            return new UserData(in);
        }

        @Override
        public UserData[] newArray(int size) {
            return new UserData[size];
        }
    };

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UserData that = (UserData) o;
        return birthday == that.birthday
                && createdAt == that.createdAt
                && lastLogin == that.lastLogin
                && Objects.equals(userId, that.userId)
                && Objects.equals(name, that.name)
                && Objects.equals(displayName, that.displayName)
                && Objects.equals(email, that.email)
                && Objects.equals(profileUrl, that.profileUrl)
                && Objects.equals(username, that.username)
                && Objects.equals(bio, that.bio)
                && Objects.equals(gender, that.gender)
                && Objects.equals(location, that.location);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, name, displayName, email, profileUrl,
                username, bio, gender, location, birthday, createdAt, lastLogin);
    }

    @NonNull
    @Override
    public String toString() {
        return "UserData(userId=" + userId
                + ", name=" + name
                + ", displayName=" + displayName
                + ", email=" + email
                + ", profileUrl=" + profileUrl
                + ", username=" + username
                + ", bio=" + bio
                + ", gender=" + gender
                + ", location=" + location
                + ", birthday=" + birthday
                + ", createdAt=" + createdAt
                + ", lastLogin=" + lastLogin + ")";
    }
}