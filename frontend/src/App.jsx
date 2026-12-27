import React from "react";
import { Navigate, Route, Routes } from "react-router-dom";
import { ErrorBoundary } from "react-error-boundary";
import AppNavbar from "./AppNavbar";
import Home from "./home";
import MemberList from "./receptionist/members/MemberList";
import PrivateRoute from "./privateRoute";
import EditMember from "./receptionist/members/EditMember";
import SubstituteInstructor from "./gymOwner/classes/SubstituteInstructor";
import Login from "./auth/login";
import Logout from "./auth/logout";
import ClassSchedule from "./member/ClassSchedule";
import ClassSessionList from "./gymOwner/classes/ClassSessionList";
import CreateClassSession from "./gymOwner/classes/CreateClassSession";
import EditClassSession from "./gymOwner/classes/EditClassSession";
import Dashboard from "./dashboard";
import tokenService from "./services/token.service";
import MembershipServices from "./gymOwner/memberships/MembershipEditGymOwner";
import GymsList from "./gymOwner/gymsList"
import EditGym from "./gymOwner/gymEdit"
import InstructorListGymOwner from "./gymOwner/instructors/InstructorListGymOwner";
import InstructorEditGymOwner from "./gymOwner/instructors/InstructorEditGymOwner";
import MemberRegistration from "./receptionist/members/MemberRegistration";
import MedicalCertificateManagement from "./receptionist/medicalCertificates/MedicalCertificateManagement";
import CheckIn from "./receptionist/checkIn/CheckIn";
import PaymentManagement from "./receptionist/payments/PaymentManagement";
import AvailabilityInstructor from "./instructor/availability/InstructorAvailability";
import InstructorClasses from "./instructor/classes/InstructorClasses";
import MemberProfile from "./member/MemberProfile";
import UserProfile from "./profile/UserProfile";
import MemberMembership from "./member/MemberMembership";
import MemberQuestions from "./member/MemberQuestions";
import ReceptionistQuestions from "./receptionist/memberQuestions/ReceptionistQuestions";

function ErrorFallback({ error, resetErrorBoundary }) {
  return (
    <div role="alert">
      <p>Something went wrong:</p>
      <pre>{error.message}</pre>
      <button onClick={resetErrorBoundary}>Try again</button>
    </div>
  )
}

function App() {
  const storedJwt = tokenService.getLocalAccessToken();
  const claims = tokenService.getAccessTokenClaims(storedJwt);
  const jwt = claims ? storedJwt : null;
  const roles = Array.isArray(claims?.authorities) ? claims.authorities : [];


  let ownerRoutes = <></>;
  let userRoutes = <></>;
  let instructorRoutes = <></>;
  let memberRoutes = <></>;
  let publicRoutes = <></>;
  let gymOwnerRoutes = <></>;
  let receptionistRoutes = <></>;
  let adminRoutes = <></>;

  roles.forEach((role) => {

    if (role === "INSTRUCTOR") {
      instructorRoutes = (
        <>
          <Route path="/myClasses" element={<PrivateRoute><InstructorClasses /></PrivateRoute>} />
          <Route path="/availability" element={<PrivateRoute><AvailabilityInstructor /></PrivateRoute>} />
        </>)
    }
    if (role === "GYM_OWNER") {
      gymOwnerRoutes = (
        <>
          <Route path="/gyms" exact={true} element={<PrivateRoute><GymsList /></PrivateRoute>} />
          <Route path="/gyms/:id" exact={true} element={<PrivateRoute><EditGym /></PrivateRoute>} />
          <Route path="/instructors" exact={true} element={<PrivateRoute><InstructorListGymOwner /></PrivateRoute>} />
          <Route path="/instructors/:id" exact={true} element={<PrivateRoute><InstructorEditGymOwner /></PrivateRoute>} />
          <Route path="/membership-services" element={<PrivateRoute><MembershipServices /></PrivateRoute>} />
          <Route path="/manage-classes" element={<PrivateRoute><ClassSessionList /></PrivateRoute>} />
          <Route path="/manage-classes/new" element={<PrivateRoute><CreateClassSession /></PrivateRoute>} />
          <Route path="/manage-classes/:id/edit" element={<PrivateRoute><EditClassSession /></PrivateRoute>} />
          <Route path="/manage-classes/:id/substitute" element={<PrivateRoute><SubstituteInstructor /></PrivateRoute>} />
          <Route path="/members" element={<PrivateRoute><MemberList readOnly /></PrivateRoute>} />
          <Route path="/members/:id/edit" element={<PrivateRoute><EditMember readOnly /></PrivateRoute>} />
        </>)
    }
    if (role === "MEMBER") {
      memberRoutes = (
        <>
        <Route path="/class-schedule" element={<PrivateRoute><ClassSchedule /></PrivateRoute>} />
        <Route path="/my-membership" element={<PrivateRoute><MemberMembership /></PrivateRoute>} />
        <Route path="/my-questions" element={<PrivateRoute><MemberQuestions /></PrivateRoute>} />
        </>
      );
    }

    if (role === "ADMIN") {
      adminRoutes = (
        <>
          <Route path="/members" element={<PrivateRoute><MemberList /></PrivateRoute>} />
          <Route path="/members/:id/edit" element={<PrivateRoute><EditMember /></PrivateRoute>} />
        </>
      );
    }

    if (role === "RECEPTIONIST") {
    receptionistRoutes = (
      <>
        <Route
          path="/NewMember"
          element={
            <PrivateRoute>
              <MemberRegistration />
            </PrivateRoute>
          }
        />

        <Route
          path="/members"
          element={
            <PrivateRoute>
              <MemberList />
            </PrivateRoute>
          }
        />

        <Route path="/editMember" element={<Navigate to="/members" replace />} />

        <Route
          path="/members/:id/edit"
          element={
            <PrivateRoute>
              <EditMember />
            </PrivateRoute>
          }
        />

        <Route
          path="/medical-certificates"
          element={
            <PrivateRoute>
              <MedicalCertificateManagement />
            </PrivateRoute>
          }
        />

        <Route
          path="/member-questions"
          element={
            <PrivateRoute>
              <ReceptionistQuestions />
            </PrivateRoute>
          }
        />

        <Route
          path="/check-in"
          element={
            <PrivateRoute>
              <CheckIn />
            </PrivateRoute>
          }
        />

        <Route
          path="/payments"
          element={
            <PrivateRoute>
              <PaymentManagement />
            </PrivateRoute>
          }
        />

        <Route
          path="/reception-memberships"
          element={
            <PrivateRoute>
              <PaymentManagement />
            </PrivateRoute>
          }
        />
      </>
    );
  }

})
if (!jwt) {
  publicRoutes = (
    <>
      <Route path="/login" element={<Login />} />
    </>
  )
} else {
  userRoutes = (
    <>
      <Route path="/dashboard" element={<PrivateRoute><Dashboard /></PrivateRoute>} />
      <Route path="/profile" element={<PrivateRoute>{roles.includes("MEMBER") ? <MemberProfile /> : <UserProfile />}</PrivateRoute>} />
      <Route path="/logout" element={<Logout />} />
      <Route path="/login" element={<Login />} />
    </>
  )
}

return (
  <div>
    <ErrorBoundary FallbackComponent={ErrorFallback} >
      <AppNavbar />
      <Routes>
        <Route path="/" exact={true} element={jwt ? <Navigate to="/dashboard" replace /> : <Home />} />
        {publicRoutes}
        {userRoutes}
        {memberRoutes}
        {ownerRoutes}
        {instructorRoutes}
        {gymOwnerRoutes}
        {receptionistRoutes}
        {adminRoutes}
      </Routes>
    </ErrorBoundary>
  </div>
);
}

export default App;
