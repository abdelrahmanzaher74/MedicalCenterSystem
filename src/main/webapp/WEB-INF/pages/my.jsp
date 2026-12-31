<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="My appointments" active="my">
    <div class="head"><h1>${f:t('My appointments')}</h1><a class="button" href="#book"><m:icon name="plus"/>${f:t('Book a visit')}</a></div>
    <c:if test="${not empty inLine}">
        <section class="line" aria-live="polite">
            <c:choose>
                <c:when test="${inLine.inside}"><p>${f:t('It is your turn. The doctor is waiting for you.')}</p></c:when>
                <c:when test="${before eq 0}"><p>${f:t('You are next. Stay close, the doctor will call you.')}</p></c:when>
                <c:otherwise><strong>${before}</strong><p>${f:t(before eq 1 ? 'patient before you' : 'patients before you')}</p></c:otherwise>
            </c:choose>
        </section>
    </c:if>
    <section class="card">
        <h2>${f:t('Coming up')}</h2>
        <c:choose>
            <c:when test="${empty upcoming}"><p class="empty">${f:t('You have no upcoming appointments. Book one below.')}</p></c:when>
            <c:otherwise>
                <ol class="people">
                    <c:forEach items="${upcoming}" var="a">
                        <li class="tone-${f:tone(a.doctor.id)}"><span class="when">${f:time(a.startsAt)}<small>${f:shortDay(a.startsAt)}</small></span>
                            <div><strong><bdi><c:out value="${f:t(a.doctor.name)}"/></bdi></strong> <span class="with"><c:out value="${f:t(a.doctor.specialization)}"/>&#32;· ${f:money(a.price)}</span></div>
                            <div class="end"><c:choose>
                                <c:when test="${a.inside or a.waiting}"><m:status value="${a.inside ? 'INSIDE' : 'WAITING'}"/></c:when>
                                <c:otherwise><form method="post" action="my" data-confirm="${f:t('Cancel this appointment?')}">
                                    <input type="hidden" name="action" value="cancel"><input type="hidden" name="id" value="${a.id}"><button class="quiet danger small">${f:t('Cancel')}</button>
                                </form></c:otherwise>
                            </c:choose></div></li>
                    </c:forEach>
                </ol>
            </c:otherwise>
        </c:choose>
    </section>
    <c:if test="${not empty operations}">
        <section class="card">
            <h2>${f:t('My operations')}</h2>
            <ol class="people">
                <c:forEach items="${operations}" var="o">
                    <li class="tone-${f:tone(o.doctor.id)}"><span class="when"><c:choose><c:when test="${empty o.startsAt}"><m:icon name="clock"/></c:when><c:otherwise>${f:time(o.startsAt)}<small>${f:shortDay(o.startsAt)}</small></c:otherwise></c:choose></span>
                        <div><strong><bdi><c:out value="${f:t(o.name)}"/></bdi></strong> <span class="with"><bdi><c:out value="${f:t(o.doctor.name)}"/></bdi><c:if test="${not empty o.room}">&#32;· <c:out value="${f:t(o.room.name)}"/></c:if></span>
                            <c:choose>
                                <c:when test="${o.status eq 'REQUESTED'}"><p class="note-text">${f:t('Reception will choose the day and tell you.')}</p></c:when>
                                <c:when test="${o.status eq 'PLANNED' and not empty o.instructions}"><p class="note-text" dir="auto"><c:out value="${f:t(o.instructions)}"/></p></c:when>
                            </c:choose></div>
                        <div class="end"><m:status value="${o.status}"/></div></li>
                </c:forEach>
            </ol>
        </section>
    </c:if>
    <section class="card" id="book">
        <h2>${f:t('Book a visit')}</h2>
        <m:booking page="my"/>
    </section>
    <c:if test="${not empty past}">
        <section class="card">
            <h2>${f:t('Earlier')}</h2>
            <ol class="people">
                <c:forEach items="${past}" var="a">
                    <li><span class="when">${f:time(a.startsAt)}<small>${f:shortDay(a.startsAt)}</small></span>
                        <div><bdi><c:out value="${f:t(a.doctor.name)}"/></bdi> <span class="with"><c:out value="${f:t(a.doctor.specialization)}"/></span></div>
                        <div class="end"><c:if test="${not empty a.medicines}"><a class="button quiet small" href="visit?id=${a.id}"><m:icon name="pill"/>${f:t('Prescription')}</a></c:if><m:status value="${a.status}"/></div></li>
                </c:forEach>
            </ol>
        </section>
    </c:if>
</m:page>
