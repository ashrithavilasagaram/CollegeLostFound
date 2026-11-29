# Manual Test Guide

Use two student accounts and one admin account.

## A. Prepare accounts
1. Register Student A and include a phone number (optional).
2. Register Student B and include a phone number (optional).
3. Register an Admin account.
4. In MySQL Workbench, run:
   `UPDATE users SET role='ADMIN' WHERE email='admin-email@example.com';`
5. Log out and log in again as Admin so the session receives the ADMIN role.

## B. Test automatic matching
1. Log in as Student A.
2. Report LOST: item name `Black Wallet`, category `Wallet`, location `Library`, date today.
3. Log out and log in as Student B.
4. Report FOUND with the same details and date today.
5. Log out and log in as Admin.
6. In Pending found-item reports, approve Student B's report.
7. Log out and log in as Student A.
8. Refresh My Smart Matches. A possible match should appear with a score.
9. Submit a claim using a private detail that is not visible in the public report.
10. Log in as Admin and approve the claim.
11. Log in as Student A or Student B. The approved contact details should appear.
12. Admin can mark the item as Returned after handover.

## C. Test date validation
- Try submitting a LOST report with tomorrow's date: it must be rejected.
- Try submitting a FOUND report with tomorrow's date: it must be rejected.
- Submit LOST and FOUND reports with the same date: allowed.
- Submit LOST on day 1 and FOUND on day 2: allowed.
- A found date earlier than the matching lost date must not create a match.

## D. Expected permissions
- A regular student cannot open admin endpoints.
- A student can claim only a match for a LOST report they submitted.
- Contact details are returned to the claimant/finder only after admin approval.
- Public report cards do not display phone numbers or email addresses.
