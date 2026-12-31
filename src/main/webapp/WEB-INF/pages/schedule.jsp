<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="My schedule" active="schedule">
    <div class="head"><h1>${f:day(day)}</h1><m:dayPicker page="schedule"/></div>
    <c:choose>
        <c:when test="${empty board.rows}"><p class="empty">${f:t('Nothing on this day.')}</p></c:when>
        <c:otherwise><m:board board="${board}" label="Your day" now="${now}"/></c:otherwise>
    </c:choose>
    <c:if test="${not empty inside or not empty waiting}">
        <section class="card">
            <h2>${f:t('Outside your door')}</h2>
            <ol class="people">
                <c:forEach items="${inside}" var="a">
                    <li><m:mark name="${a.patient.name}"/>
                        <div><strong><bdi><c:out value="${a.patient.name}"/></bdi></strong> <span class="with">${f:time(a.startsAt)}</span></div>
                        <div class="end"><m:status value="INSIDE"/><a class="button small" href="visit?id=${a.id}">${f:t('Open the visit')}</a></div></li>
                </c:forEach>
                <c:forEach items="${waiting}" var="a">
                    <li><m:mark name="${a.patient.name}"/>
                        <div><strong><bdi><c:out value="${a.patient.name}"/></bdi></strong> <span class="with">${f:t1('Booked for {0}', a.startsAt)}&#32;· ${f:t1('here since {0}', a.arrivedAt)}</span></div>
                        <form method="post" action="schedule" class="end"><input type="hidden" name="id" value="${a.id}"><button class="small"><m:icon name="enter"/>${f:t('Call in')}</button></form></li>
                </c:forEach>
            </ol>
        </section>
    </c:if>
    <div class="columns">
        <section class="card">
            <h2>${f:t('Visits')}&#32;<small>${fn:length(visits)}</small></h2>
            <c:choose>
                <c:when test="${empty visits}"><p class="empty">${f:t('No visits on this day.')}</p></c:when>
                <c:otherwise>
                    <ol class="people">
                        <c:forEach items="${visits}" var="a">
                            <li><span class="when">${f:time(a.startsAt)}</span>
                                <div><a href="visit?id=${a.id}"><strong><bdi><c:out value="${a.patient.name}"/></bdi></strong></a>
                                    <span class="with">${f:age(a.patient.birthDate)}<c:if test="${not empty a.service}">&#32;· <c:out value="${f:t(a.service.name)}"/></c:if><c:if test="${not empty a.medicines}">&#32;· ${f:t1('Medicines: {0}', fn:length(a.medicines))}</c:if></span>
                                    <c:if test="${not empty a.note}"><p class="note-text" dir="auto"><c:out value="${f:t(a.note)}"/></p></c:if></div>
                                <div class="end"><m:status value="${a.inside ? 'INSIDE' : a.waiting ? 'WAITING' : a.status}"/></div></li>
                        </c:forEach>
                    </ol>
                </c:otherwise>
            </c:choose>
        </section>
        <section class="card">
            <h2>${f:t('Operations')}&#32;<small>${fn:length(operations)}</small></h2>
            <c:choose>
                <c:when test="${empty operations}"><p class="empty">${f:t('No operations on this day.')}</p></c:when>
                <c:otherwise>
                    <ol class="people">
                        <c:forEach items="${operations}" var="o">
                            <li class="tone-${f:tone(o.doctor.id)}"><span class="when">${f:time(o.startsAt)}</span>
                                <div><a href="operations#o${o.id}"><strong><bdi><c:out value="${f:t(o.name)}"/></bdi></strong></a> <span class="with"><bdi><c:out value="${o.patient.name}"/></bdi> · <c:out value="${f:t(o.room.name)}"/>&#32;· ${f:length(o.minutes)}</span></div>
                                <div class="end"><m:status value="${o.status}"/></div></li>
                        </c:forEach>
                    </ol>
                </c:otherwise>
            </c:choose>
        </section>
    </div>
</m:page>
