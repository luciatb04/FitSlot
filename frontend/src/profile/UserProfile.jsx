import ProfileInfo from "./ProfileInfo";

export default function UserProfile() {
  return (
    <main className="member-profile-page">
      <div className="member-profile-card">
        <h1>My profile</h1>
        <ProfileInfo />
      </div>
    </main>
  );
}
