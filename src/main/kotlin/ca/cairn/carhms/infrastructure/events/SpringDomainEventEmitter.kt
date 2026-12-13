package ca.cairn.carhms.infrastructure.events

import ca.cairn.carhms.domain.common.DomainEvent
import ca.cairn.carhms.domain.common.DomainEventEmitter
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Component

/** Adaptateur : publie les événements de domaine comme événements Spring (écoutables par @EventListener). */
@Component
class SpringDomainEventEmitter(private val publisher: ApplicationEventPublisher) : DomainEventEmitter {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun emit(event: DomainEvent) {
        log.info("Événement de domaine : {}", event)
        publisher.publishEvent(event)
    }
}
