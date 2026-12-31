<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="My schedule" active="schedule">
    <h1>${f:day(day)}</h1>
    <form method="get" action="schedule" class="day-picker" data-autosubmit>
        <a class="button quiet" href="schedule?day=${f:plusDays(day, -1)}">Previous day</a>
        <label><span class="hidden">Day</span><input type="date" name="day" value="${day}" required></label>
        <a class="button quiet" href="schedule?day=${f:plusDays(day, 1)}">Next day</a>
        <button class="quiet no-script">Show</button>
    </form>
    <c:choose>
        <c:when test="${empty appointments}"><p class="empty">No visits on this day.</p></c:when>
        <c:otherwise>
            <ol class="rail visits">
                <c:forEach items="${appointments}" var="a">
                    <li class="${fn:toLowerCase(a.status)}"><time>${f:time(a.startsAt)}</time>
                        <div>
                            <a href="patient?id=${a.patient.id}"><strong><bdi><c:out value="${a.patient.name}"/></bdi></strong></a>
                            <span class="with">${f:age(a.patient.birthDate)}<c:if test="${not empty a.service}">, <c:out value="${a.service.name}"/></c:if></span>
                            <c:choose>
                                <c:when test="${canFinish}">
                                    <form method="post" action="schedule" class="result">
                                        <input type="hidden" name="id" value="${a.id}"><input type="hidden" name="day" value="${day}">
                                        <label class="field"><span>Note for the file <small>optional</small></span><textarea name="note" rows="2" maxlength="1000" dir="auto"><c:out value="${a.note}"/></textarea></label>
                                        <button name="result" value="DONE">Save as done</button>
                                        <button name="result" value="NO_SHOW" class="quiet">Did not come</button>
                                    </form>
                                </c:when>
                                <c:when test="${not empty a.note}"><p class="note-text" dir="auto"><c:out value="${a.note}"/></p></c:when>
                            </c:choose>
                        </div>
                        <m:status value="${a.status}"/></li>
                </c:forEach>
            </ol>
        </c:otherwise>
    </c:choose>
</m:page>
