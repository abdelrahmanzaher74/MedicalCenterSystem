<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="My appointments" active="my">
    <h1>My appointments</h1>
    <section>
        <h2>Coming up</h2>
        <c:choose>
            <c:when test="${empty upcoming}"><p class="empty">You have no upcoming appointments. Book one below.</p></c:when>
            <c:otherwise>
                <ol class="rail dated">
                    <c:forEach items="${upcoming}" var="a">
                        <li class="booked"><time>${f:day(a.startsAt)}&#32;<span>${f:time(a.startsAt)}</span></time>
                            <div><strong><bdi><c:out value="${a.doctor.name}"/></bdi></strong> <span class="with"><c:out value="${a.doctor.specialization}"/>, ${f:money(a.doctor.price)}</span></div>
                            <form method="post" action="my" data-confirm="Cancel this appointment?">
                                <input type="hidden" name="action" value="cancel"><input type="hidden" name="id" value="${a.id}"><button class="quiet danger">Cancel</button>
                            </form></li>
                    </c:forEach>
                </ol>
            </c:otherwise>
        </c:choose>
    </section>
    <section class="card" id="book">
        <h2>Book a visit</h2>
        <m:booking page="my"/>
    </section>
    <c:if test="${not empty past}">
        <section>
            <h2>Earlier</h2>
            <ol class="rail dated">
                <c:forEach items="${past}" var="a">
                    <li class="${fn:toLowerCase(a.status)}"><time>${f:day(a.startsAt)}&#32;<span>${f:time(a.startsAt)}</span></time>
                        <div><bdi><c:out value="${a.doctor.name}"/></bdi> <span class="with"><c:out value="${a.doctor.specialization}"/></span></div>
                        <m:status value="${a.status}"/></li>
                </c:forEach>
            </ol>
        </section>
    </c:if>
</m:page>
