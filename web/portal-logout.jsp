<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" import="com.baturasys.view.*, com.baturasys.domain.handler.*, com.baturasys.domain.entity.*, com.baturasys.util.*" %><%
Ctx c = new Ctx(request, response);
c.logoutAll();
c.redirect(c.BASE + "index.jsp");
%>
