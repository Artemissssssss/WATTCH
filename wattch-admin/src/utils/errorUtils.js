export function getErrorMessage(error) {
  switch (error?.code) {
    case "auth/invalid-credential":
    case "auth/wrong-password":
    case "auth/user-not-found":
      return "Incorrect email or password. Please try again.";
    case "auth/invalid-email":
      return "Please enter a valid email address.";
    case "auth/too-many-requests":
      return "Too many attempts. Please try again later.";
    case "auth/network-request-failed":
      return "Network error. Check your internet connection.";
    case "auth/user-disabled":
      return "This account has been disabled.";
    case "permission-denied":
    case "firestore/permission-denied":
      return "Firebase denied access. Check your Firestore security rules.";
    default:
      return error?.message || "Something went wrong. Please try again.";
  }
}
