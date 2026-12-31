<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%-- The frame around every page: head, menu for the role, messages. --%>
<%@ attribute name="title" required="true" %>
<%@ attribute name="active" required="false" %>
<c:set var="root" value="${pageContext.request.contextPath}/"/>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${title}"/> · Medical Center</title>
    <link rel="icon" href="${root}assets/icon.svg" type="image/svg+xml">
    <link rel="stylesheet" href="${root}assets/site.css">
    <script src="${root}assets/site.js" defer></script>
</head>
<body<c:if test="${not empty me and not me.mayChange()}"> class="look-only"</c:if>>
<a class="skip" href="#content">Skip to content</a>
<c:if test="${demo}">
    <p class="demo-bar"><strong>Demo.</strong> Every record is made up. Other visitors can see what you type, so do not enter real details.</p>
</c:if>
<c:if test="${not empty me}">
    <header class="top">
        <a class="brand" href="${root}home"><img src="${root}assets/icon.svg" alt="" width="28" height="28">Medical Center</a>
        <details class="menu" open>
            <summary>Menu</summary>
            <nav aria-label="Main">
                <c:set var="items" value="${me.role eq 'PATIENT' ? 'my:My appointments'
                    : me.role eq 'DOCTOR' ? 'schedule:My schedule,blood:Blood types'
                    : me.role eq 'RECEPTION' ? 'dashboard:Today,appointments:Appointments,patients:Patients,doctors:Doctors,blood:Blood types'
                    : 'dashboard:Today,appointments:Appointments,patients:Patients,doctors:Doctors,staff:Staff,equipment:Equipment,maintenance:Maintenance,blood:Blood types,reports:Reports'}"/>
                <c:if test="${me.role eq 'ADMIN' and not me.demo}"><c:set var="items" value="${items},accounts:Accounts"/></c:if>
                <c:forTokens items="${items}" delims="," var="item">
                    <c:set var="link" value="${fn:substringBefore(item, ':')}"/>
                    <a href="${root}${link}"<c:if test="${link eq active}"> aria-current="page"</c:if>>${fn:substringAfter(item, ':')}</a>
                </c:forTokens>
            </nav>
        </details>
        <div class="who">
            <a href="${root}account"><bdi><c:out value="${me.name}"/></bdi></a>
            <form method="post" action="${root}logout"><button class="link">Sign out</button></form>
        </div>
    </header>
</c:if>
<main id="content">
    <c:if test="${not empty me and not me.mayChange()}"><p class="message note">This demo admin sees everything and changes nothing.</p></c:if>
    <c:if test="${not empty problem}"><p class="message bad" role="alert"><c:out value="${problem}"/></p></c:if>
    <c:if test="${empty problem and not empty param.done}">
        <p class="message good" role="status"><c:choose>
            <c:when test="${param.done eq 'booked'}">The appointment is booked.</c:when>
            <c:when test="${param.done eq 'cancelled'}">The appointment is cancelled.</c:when>
            <c:when test="${param.done eq 'deleted'}">Deleted.</c:when>
            <c:when test="${param.done eq 'reset'}">The demo is back as it was on the first day.</c:when>
            <c:otherwise>Saved.</c:otherwise>
        </c:choose></p>
    </c:if>
    <jsp:doBody/>
</main>
</body>
</html>
