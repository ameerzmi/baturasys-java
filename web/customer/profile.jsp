<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" import="java.util.*, com.baturasys.view.*, com.baturasys.domain.handler.*, com.baturasys.domain.entity.*, com.baturasys.util.*" %><%
Ctx c = new Ctx(request, response);

if (!c.requireCustomer()) return;
Row customer = c.currentCustomer();

Row profile = CustomerHandler.getProfile(customer.i("id"));

String profileError = "", pwError = "";

if (c.isPost()) {
    String action = c.post("_action");

    if (action.equals("update_profile")) {
        String name  = c.postTrim("name");
        String email = c.postTrim("email");
        try {
            String phone = CustomerHandler.updateProfile(customer.i("id"), name, c.postTrim("phone"), email);
            customer.put("name", name);
            customer.put("email", email);
            customer.put("phone", phone);
            c.sessSet("customer", customer);
            c.setFlash("Profile updated", "ok");
            c.redirect(c.BASE + "customer/profile.jsp");
            return;
        } catch (HandlerException e) {
            profileError = e.getMessage();
        }
    } else if (action.equals("change_password")) {
        try {
            CustomerHandler.changePassword(customer.i("id"), c.post("old_pw"), c.post("new_pw"));
            c.setFlash("Password updated.", "ok");
            c.redirect(c.BASE + "customer/profile.jsp");
            return;
        } catch (HandlerException e) {
            pwError = e.getMessage();
        }
    } else if (action.equals("delete_account")) {
        try {
            // Personal details are removed but the row is kept so past bookings still tally up
            CustomerHandler.deleteAccount(customer.i("id"));
            c.logoutAll();
            c.setFlash("Account deactivated", "ok");
            c.redirect(c.BASE + "index.jsp");
            return;
        } catch (HandlerException e) {
            profileError = e.getMessage();
        }
    }
}
%><%= c.pageHead("Profile") %><%= c.customerNav() %>

<div class="bsy-screen" style="max-width:700px;margin:0 auto;padding:34px 24px 80px">
  <h2 style="font-size:24px;font-weight:800;letter-spacing:-.5px;margin-bottom:4px">My profile</h2>
  <p class="fs-14 text-muted mb-22">Manage your account details and password.</p>

  <% if (!profileError.isEmpty()) { %>
    <div class="error-box mb-18"><%= Fn.h(profileError) %></div>
  <% } %>

  <!-- Profile form -->
  <form method="POST" class="card card-p mb-18">
    <input type="hidden" name="_action" value="update_profile">
    <div class="fw-800 fs-14 mb-14">Personal information</div>
    <div class="field"><label>Full name</label><input type="text" name="name" value="<%= Fn.h(profile.s("name")) %>" required></div>
    <div class="field"><label>Phone</label><input type="text" name="phone" placeholder="012-3456789" value="<%= Fn.h(profile.str("phone")) %>"></div>
    <div class="field"><label>Email</label><input type="email" name="email" value="<%= Fn.h(profile.s("email")) %>" required></div>
    <button type="submit" class="btn btn-brand">Save profile</button>
  </form>

  <!-- Password form -->
  <form method="POST" class="card card-p mb-18">
    <input type="hidden" name="_action" value="change_password">
    <div class="fw-800 fs-14 mb-14">Change password</div>
    <div class="field"><label>Current password</label><input type="password" name="old_pw" placeholder="••••••••" required></div>
    <div class="field"><label>New password</label><input type="password" name="new_pw" placeholder="8+ letters &amp; numbers" required></div>
    <% if (!pwError.isEmpty()) { %><div class="error-box mb-14"><%= Fn.h(pwError) %></div><% } %>
    <button type="submit" class="btn btn-brand">Update password</button>
  </form>

  <!-- Danger zone -->
  <div class="card card-p" style="border-color:var(--danger)">
    <div class="fw-800 fs-14 mb-6" style="color:var(--danger)">Danger zone</div>
    <div class="fs-13 text-muted mb-14">Deactivating your account will sign you out and remove your personal details (name, email, phone, IC number). Past booking records are kept for audit purposes.</div>
    <form method="POST" id="deactivate-form">
      <input type="hidden" name="_action" value="delete_account">
      <button type="button" class="btn" style="background:var(--danger-bg);color:var(--danger);border:none" onclick="openModal('modal-deactivate')">Deactivate account</button>
    </form>
  </div>

  <div class="mt-18">
    <form method="POST" action="<%= c.BASE %>logout.jsp">
      <button class="btn btn-ghost">Log out</button>
    </form>
  </div>
</div>

<!-- Deactivate confirm modal -->
<div class="bsy-overlay" id="modal-deactivate">
  <div class="bsy-modal" style="max-width:400px">
    <div class="fw-800" style="font-size:17px;margin-bottom:6px">Deactivate account?</div>
    <div class="fs-13 text-muted mb-18">Are you sure you want to deactivate your account? Your personal details will be removed. This action cannot be undone.</div>
    <div class="flex gap-10">
      <button class="btn btn-ghost flex-1" onclick="closeModal('modal-deactivate')">Cancel</button>
      <button class="btn flex-1" style="background:var(--danger);color:#fff;border:none" onclick="document.getElementById('deactivate-form').submit()">Yes, deactivate</button>
    </div>
  </div>
</div>

<%= c.customerFooter() %><%= c.pageFoot() %>
