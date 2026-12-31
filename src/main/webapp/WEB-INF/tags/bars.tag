<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%-- A simple bar chart. The number is written next to each bar, so it also works for people who cannot see the bars. --%>
<%@ attribute name="bars" required="true" type="java.lang.Object" %>
<%@ attribute name="none" required="true" %>
<c:choose>
    <c:when test="${fn:length(bars) eq 0}"><p class="empty">${none}</p></c:when>
    <c:otherwise>
        <table class="bars"><tbody>
            <c:forEach items="${bars}" var="bar">
                <tr><th scope="row"><bdi><c:out value="${bar.name}"/></bdi></th><td><progress max="100" value="${bar.percent}" aria-hidden="true"></progress></td><td class="number">${bar.count}</td></tr>
            </c:forEach>
        </tbody></table>
    </c:otherwise>
</c:choose>
