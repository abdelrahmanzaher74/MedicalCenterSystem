<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="My operations" active="operations">
    <div class="head"><h1>${f:t('My operations')}</h1></div>
    <div class="columns">
        <section class="card">
            <h2>${f:t('Coming up')}</h2>
            <c:choose>
                <c:when test="${empty ahead}"><p class="empty">${f:t('Nothing is planned for you yet.')}</p></c:when>
                <c:otherwise>
                    <ol class="people">
                        <c:forEach items="${ahead}" var="o">
                            <li class="tone-${f:tone(o.doctor.id)}" id="o${o.id}"><span class="when">${f:time(o.startsAt)}<small>${f:shortDay(o.startsAt)}</small></span>
                                <div><strong><bdi><c:out value="${f:t(o.name)}"/></bdi></strong> <span class="with"><a href="patient?id=${o.patient.id}"><bdi><c:out value="${o.patient.name}"/></bdi></a> · <c:out value="${f:t(o.room.name)}"/>&#32;· ${f:length(o.minutes)}</span></div>
                                <div class="end"><c:if test="${o.urgent}"><m:status value="URGENT"/></c:if><m:status value="${o.status}"/></div>
                                <c:choose>
                                    <c:when test="${o.status eq 'RUNNING'}">
                                        <form method="post" action="operations" class="more stack"><input type="hidden" name="action" value="finish"><input type="hidden" name="id" value="${o.id}">
                                            <label class="field"><span>${f:t('Report')}&#32;<small>${f:t('only you and the admin see it')}</small></span><textarea name="report" rows="3" maxlength="2000" dir="auto"></textarea></label>
                                            <div><button class="small"><m:icon name="check"/>${f:t('End the operation')}</button></div></form>
                                    </c:when>
                                    <c:when test="${not o.startsAt.toLocalDate().isAfter(today)}">
                                        <form method="post" action="operations" class="more"><input type="hidden" name="action" value="start"><input type="hidden" name="id" value="${o.id}"><button class="small">${f:t('Start')}</button></form>
                                    </c:when>
                                </c:choose></li>
                        </c:forEach>
                    </ol>
                </c:otherwise>
            </c:choose>
        </section>
        <section class="card">
            <h2>${f:t('Waiting for reception')}</h2>
            <c:choose>
                <c:when test="${empty requests}"><p class="empty">${f:t('To ask for an operation, open one of your patients.')}</p></c:when>
                <c:otherwise><m:requests/></c:otherwise>
            </c:choose>
        </section>
    </div>
    <c:if test="${not empty past}">
        <section class="card">
            <h2>${f:t('Done')}</h2>
            <ol class="people">
                <c:forEach items="${past}" var="o">
                    <li id="o${o.id}"><span class="when">${f:shortDay(o.startsAt)}</span>
                        <div><strong><bdi><c:out value="${f:t(o.name)}"/></bdi></strong> <span class="with"><a href="patient?id=${o.patient.id}"><bdi><c:out value="${o.patient.name}"/></bdi></a></span>
                            <c:if test="${not empty o.report}"><p class="note-text" dir="auto"><c:out value="${f:t(o.report)}"/></p></c:if></div></li>
                </c:forEach>
            </ol>
        </section>
    </c:if>
</m:page>
