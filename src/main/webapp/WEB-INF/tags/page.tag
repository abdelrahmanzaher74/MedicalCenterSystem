<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<%-- The frame around every page: head, menu for the role, messages. --%>
<%@ attribute name="title" required="true" %>
<%@ attribute name="active" required="false" %>
<c:set var="root" value="${pageContext.request.contextPath}/"/>
<c:set var="arabic" value="${f:arabic()}"/>
<c:set var="path" value="${requestScope['jakarta.servlet.forward.servlet_path']}"/>
<c:set var="query" value="${requestScope['jakarta.servlet.forward.query_string']}"/>
<!DOCTYPE html>
<html lang="${arabic ? 'ar' : 'en'}" dir="${arabic ? 'rtl' : 'ltr'}">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${f:t(title)}"/>&#32;· ${f:t('Medical Center')}</title>
    <link rel="icon" href="${root}assets/icon.svg?v=${version}" type="image/svg+xml">
    <link rel="stylesheet" href="${root}assets/site.css?v=${version}">
    <script src="${root}assets/site.js?v=${version}" defer></script>
</head>
<body<c:if test="${not empty me and not me.mayChange()}"> class="look-only"</c:if>>
<a class="skip" href="#content">${f:t('Skip to content')}</a>
<c:if test="${demo}">
    <p class="demo-bar"><strong>${f:t('Demo.')}</strong> ${f:t('Every record is made up. Other visitors can see what you type, so do not enter real details.')}</p>
</c:if>
<c:if test="${not empty me}"><div class="frame">
    <header class="side">
        <a class="brand" href="${root}home"><img src="${root}assets/icon.svg?v=${version}" alt="" width="32" height="32">${f:t('Medical Center')}</a>
        <details class="menu" open>
            <summary>${f:t('Menu')}</summary>
            <div class="inner">
                <nav aria-label="${f:t('Main')}">
                    <%-- address:icon:text --%>
                    <c:set var="items" value="${me.role eq 'PATIENT' ? 'my:calendar:My appointments,bills:bill:My bills'
                        : me.role eq 'DOCTOR' ? 'schedule:calendar:My schedule,operations:operations:My operations,blood:blood:Blood types'
                        : me.role eq 'RECEPTION' ? 'dashboard:today:Today,appointments:calendar:Appointments,operations:operations:Operations,patients:patients:Patients,bills:bill:Bills,doctors:doctor:Doctors,blood:blood:Blood types'
                        : 'dashboard:today:Today,appointments:calendar:Appointments,operations:operations:Operations,patients:patients:Patients,bills:bill:Bills,doctors:doctor:Doctors,staff:staff:Staff,equipment:device:Equipment,maintenance:maintenance:Maintenance,blood:blood:Blood types,reports:reports:Reports'}"/>
                    <c:if test="${me.role eq 'ADMIN' and not me.demo}"><c:set var="items" value="${items},accounts:accounts:Accounts"/></c:if>
                    <c:forTokens items="${items}" delims="," var="item">
                        <c:set var="link" value="${fn:substringBefore(item, ':')}"/><c:set var="rest" value="${fn:substringAfter(item, ':')}"/>
                        <a href="${root}${link}"<c:if test="${link eq active}"> aria-current="page"</c:if>><m:icon name="${fn:substringBefore(rest, ':')}"/>${f:t(fn:substringAfter(rest, ':'))}</a>
                    </c:forTokens>
                </nav>
                <div class="who">
                    <a href="${root}account"><m:icon name="person"/><bdi><c:out value="${f:t(me.name)}"/></bdi></a>
                    <form method="post" action="${root}language"><input type="hidden" name="back" value="<c:out value="${empty path ? 'home' : fn:substringAfter(path, '/')}${empty query ? '' : '?'}${query}"/>"><button name="to" value="${arabic ? 'en' : 'ar'}" lang="${arabic ? 'en' : 'ar'}"><m:icon name="language"/>${arabic ? 'English' : 'العربية'}</button></form>
                    <form method="post" action="${root}logout"><button><m:icon name="out" flip="true"/>${f:t('Sign out')}</button></form>
                </div>
            </div>
        </details>
    </header>
</c:if>
<main id="content"<c:if test="${empty me}"> class="alone"</c:if>>
    <c:if test="${empty me}">
        <form method="post" action="${root}language" class="tongue"><input type="hidden" name="back" value="${empty path ? 'home' : fn:substringAfter(path, '/')}"><button class="quiet small" name="to" value="${arabic ? 'en' : 'ar'}" lang="${arabic ? 'en' : 'ar'}"><m:icon name="language"/>${arabic ? 'English' : 'العربية'}</button></form>
    </c:if>
    <c:if test="${not empty me and not me.mayChange()}"><p class="message note">${f:t('This demo admin sees everything and changes nothing.')}</p></c:if>
    <c:if test="${not empty problem}"><p class="message bad" role="alert"><c:out value="${problem}"/></p></c:if>
    <c:if test="${empty problem and not empty param.done}">
        <p class="message good" role="status">${f:t(param.done eq 'booked' ? 'The appointment is booked.'
            : param.done eq 'cancelled' ? 'The appointment is cancelled.'
            : param.done eq 'deleted' ? 'Deleted.'
            : param.done eq 'reset' ? 'The demo is back as it was on the first day.'
            : param.done eq 'planned' ? 'The operation has its room and time.'
            : param.done eq 'operationCancelled' ? 'The operation is cancelled.'
            : param.done eq 'started' ? 'The operation has started.'
            : param.done eq 'asked' ? 'Reception has your request now.'
            : param.done eq 'paid' ? 'The payment is saved.'
            : param.done eq 'returned' ? 'The payment is marked as given back.' : 'Saved.')}</p>
    </c:if>
    <jsp:doBody/>
</main>
<c:if test="${not empty me}"></div></c:if>
</body>
</html>
