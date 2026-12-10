# Role permission matrix

| Permission | Administrator | Manager | Employee |
|---|---|---|---|
| DASHBOARD | Allow | Allow | Allow |
| PROFILE | Allow | Allow | Allow |
| DIRECTORY | Allow | Allow | Deny |
| CREATE_USER | Allow | Deny | Deny |
| EDIT_USER | Allow | Deny | Deny |
| DELETE_USER | Allow | Deny | Deny |
| ASSIGN_ROLE | Allow | Deny | Deny |
| MODIFY_PERMISSIONS | Allow | Deny | Deny |
| SUBMIT_REQUEST | Allow | Allow | Allow |
| APPROVE_REQUEST | Allow | Allow | Deny |
| REJECT_REQUEST | Allow | Allow | Deny |
| AUDIT | Allow | Deny | Deny |
| OWN_REQUESTS | Allow | Allow | Allow |

Approvals and rejections require an eligible request. Managers are scoped to their department. Self-review is forbidden. Employees can retrieve their own profile and requests.
