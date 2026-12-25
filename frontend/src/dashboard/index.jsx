import { jwtDecode } from "jwt-decode";
import tokenService from "../services/token.service";
import AdminDashboard from "./AdminDashboard";
import GymOwnerDashboard from "./GymOwnerDashboard";
import InstructorDashboard from "./InstructorDashboard";
import MemberDashboard from "./MemberDashboard";
import ReceptionistDashboard from "./ReceptionistDashboard";
import "./dashboard.css";

const DASHBOARDS = {
  ADMIN: AdminDashboard,
  GYM_OWNER: GymOwnerDashboard,
  RECEPTIONIST: ReceptionistDashboard,
  INSTRUCTOR: InstructorDashboard,
  MEMBER: MemberDashboard,
};

export default function Dashboard() {
  const jwt = tokenService.getLocalAccessToken();
  const { authorities = [], sub = "" } = jwt ? jwtDecode(jwt) : {};
  const RoleDashboard = DASHBOARDS[authorities.find((role) => DASHBOARDS[role])];

  return (
    <main className="dashboard-page">
      <h1>Welcome, {sub}</h1>
      {RoleDashboard
        ? <RoleDashboard />
        : <p>There is no dashboard available for your account.</p>}
    </main>
  );
}
