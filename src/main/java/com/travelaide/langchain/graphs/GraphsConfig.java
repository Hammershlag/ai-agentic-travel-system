package com.travelaide.langchain.graphs;

import com.travelaide.langchain.graphs.accommodation.AccommodationCollectorNode;
import com.travelaide.langchain.graphs.accommodation.AccommodationDomainSplitPreferencesNode;
import com.travelaide.langchain.graphs.accommodation.AccommodationSubGraph;
import com.travelaide.langchain.graphs.accommodation.HotelAgentNode;
import com.travelaide.langchain.graphs.activities.ActivitiesSubAgentsNode;
import com.travelaide.langchain.graphs.activities.ActivitiesSubGraph;
import com.travelaide.langchain.graphs.activities.ActivityClassifierNode;
import com.travelaide.langchain.graphs.domainSubGraph.AccommodationSubGraphNode;
import com.travelaide.langchain.graphs.domainSubGraph.ActivitiesSubGraphNode;
import com.travelaide.langchain.graphs.domainSubGraph.DomainResponseCollectorNode;
import com.travelaide.langchain.graphs.domainSubGraph.DomainsSubGraph;
import com.travelaide.langchain.graphs.domainSubGraph.NegotiationsSubGraphNode;
import com.travelaide.langchain.graphs.domainSubGraph.TransportationSubGraphNode;
import com.travelaide.langchain.graphs.main.AssistantNode;
import com.travelaide.langchain.graphs.main.CoordinatorNode;
import com.travelaide.langchain.graphs.main.DomainsSubGraphNode;
import com.travelaide.langchain.graphs.main.MainGraph;
import com.travelaide.langchain.graphs.main.PreferenceNode;
import com.travelaide.langchain.graphs.negotiations.ItineraryNarrationNode;
import com.travelaide.langchain.graphs.negotiations.MediatorNode;
import com.travelaide.langchain.graphs.negotiations.NegotiationPersistenceService;
import com.travelaide.langchain.graphs.negotiations.NegotiationsSubGraph;
import com.travelaide.langchain.graphs.negotiations.acceptation.AcceptationCollectorNode;
import com.travelaide.langchain.graphs.negotiations.acceptation.AccommodationDomainItineraryAcceptationNode;
import com.travelaide.langchain.graphs.negotiations.acceptation.ActivityDomainItineraryAcceptationNode;
import com.travelaide.langchain.graphs.negotiations.acceptation.TransportationDomainItineraryAcceptationNode;
import com.travelaide.langchain.graphs.negotiations.ranking.AccommodationDomainRankingNode;
import com.travelaide.langchain.graphs.negotiations.ranking.ActivityDomainRankingNode;
import com.travelaide.langchain.graphs.negotiations.ranking.RankingCollectorNode;
import com.travelaide.langchain.graphs.negotiations.ranking.TransportationDomainRankingNode;
import com.travelaide.langchain.graphs.transportation.BicycleAgentNode;
import com.travelaide.langchain.graphs.transportation.DriveAgentNode;
import com.travelaide.langchain.graphs.transportation.FlightAgentNode;
import com.travelaide.langchain.graphs.transportation.TransitAgentNode;
import com.travelaide.langchain.graphs.transportation.TransportationCollectorNode;
import com.travelaide.langchain.graphs.transportation.TransportationDomainSplitPreferencesNode;
import com.travelaide.langchain.graphs.transportation.TransportationSubGraph;
import com.travelaide.langchain.graphs.transportation.WalkAgentNode;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.GraphStateException;
import org.bsc.langgraph4j.checkpoint.BaseCheckpointSaver;
import org.bsc.langgraph4j.checkpoint.PostgresSaver;
import org.bsc.langgraph4j.serializer.std.ObjectStreamStateSerializer;
import org.bsc.langgraph4j.state.AgentState;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.sql.SQLException;
import java.util.concurrent.ExecutorService;

@Configuration
public class GraphsConfig {

  @Value("${backend.postgres.host:localhost}")
  private String dbHost;

  @Value("${backend.postgres.port.external:5432}")
  private int dbPort;

  @Value("${backend.postgres.db}")
  private String dbName;

  @Value("${backend.postgres.user}")
  private String dbUser;

  @Value("${backend.postgres.password}")
  private String dbPassword;

  @Bean
  public BaseCheckpointSaver checkpointSaver() throws SQLException {
    var genericSerializer = new ObjectStreamStateSerializer<>(AgentState::new);

    return PostgresSaver.builder()
        .host(dbHost)
        .port(dbPort)
        .database(dbName)
        .user(dbUser)
        .password(dbPassword)
        .stateSerializer(genericSerializer)
        .dropTablesFirst(false)
        .createTables(false)
        .build();
  }

  @Bean
  public CompiledGraph<MainGraph.MainState> mainGraph(
      ExecutorService graphExecutorService,
      AssistantNode assistantNode,
      PreferenceNode preferenceNode,
      CoordinatorNode coordinatorNode,
      DomainsSubGraphNode domainsSubGraphNode,
      BaseCheckpointSaver checkpointSaver)
      throws GraphStateException {
    return new MainGraph()
        .mainGraphConfiguration(
            graphExecutorService,
            assistantNode,
            preferenceNode,
            coordinatorNode,
            domainsSubGraphNode,
            checkpointSaver);
  }

  @Bean
  public CompiledGraph<DomainsSubGraph.DomainSubGraphState> domainsSubGraph(
      ExecutorService executorService,
      AccommodationSubGraphNode accommodationSubGraphNode,
      ActivitiesSubGraphNode activitiesSubGraphNode,
      TransportationSubGraphNode transportationSubGraphNode,
      NegotiationsSubGraphNode negotiationsSubGraphNode,
      DomainResponseCollectorNode domainResponseCollectorNode,
      BaseCheckpointSaver checkpointSaver)
      throws GraphStateException {
    return new DomainsSubGraph()
        .domainSubGraph(
            executorService,
            accommodationSubGraphNode,
            activitiesSubGraphNode,
            transportationSubGraphNode,
            negotiationsSubGraphNode,
            domainResponseCollectorNode,
            checkpointSaver);
  }

  @Bean
  public CompiledGraph<NegotiationsSubGraph.NegotiationsState> negotiationsSubGraph(
      ExecutorService executorService,
      BaseCheckpointSaver checkpointSaver,
      AccommodationDomainRankingNode accommodationDomainRankingNode,
      ActivityDomainRankingNode activityDomainRankingNode,
      TransportationDomainRankingNode transportationDomainRankingNode,
      RankingCollectorNode rankingCollectorNode,
      AccommodationDomainItineraryAcceptationNode accommodationDomainItineraryAcceptationNode,
      ActivityDomainItineraryAcceptationNode activityDomainItineraryAcceptationNode,
      TransportationDomainItineraryAcceptationNode transportationDomainItineraryAcceptationNode,
      AcceptationCollectorNode acceptationCollectorNode,
      ItineraryNarrationNode itineraryNarrationNode,
      MediatorNode mediatorNode,
      NegotiationPersistenceService negotiationPersistenceService)
      throws GraphStateException {
    return new NegotiationsSubGraph()
        .negotiationsSubGraph(
            executorService,
            checkpointSaver,
            accommodationDomainRankingNode,
            activityDomainRankingNode,
            transportationDomainRankingNode,
            rankingCollectorNode,
            accommodationDomainItineraryAcceptationNode,
            activityDomainItineraryAcceptationNode,
            transportationDomainItineraryAcceptationNode,
            acceptationCollectorNode,
            itineraryNarrationNode,
            mediatorNode,
            negotiationPersistenceService);
  }

  @Bean
  public CompiledGraph<AccommodationSubGraph.AccommodationSubGraphState> accommodationSubGraph(
      ExecutorService executorService,
      HotelAgentNode hotelAgentNode,
      AccommodationCollectorNode accommodationCollectorNode,
      AccommodationDomainSplitPreferencesNode accommodationDomainSplitPreferencesNode,
      BaseCheckpointSaver checkpointSaver)
      throws GraphStateException {
    return new AccommodationSubGraph()
        .accommodationSubGraph(
            executorService,
            hotelAgentNode,
            accommodationCollectorNode,
            accommodationDomainSplitPreferencesNode,
            checkpointSaver);
  }

  @Bean
  public CompiledGraph<TransportationSubGraph.TransportationSubGraphState> transportationSubGraph(
      ExecutorService graphExecutorService,
      TransportationCollectorNode transportationCollectorNode,
      TransportationDomainSplitPreferencesNode transportationDomainSplitPreferencesNode,
      FlightAgentNode flightAgentNode,
      DriveAgentNode driveAgentNode,
      BicycleAgentNode bicycleAgentNode,
      TransitAgentNode transitAgentNode,
      WalkAgentNode walkAgentNode,
      BaseCheckpointSaver checkpointSaver)
      throws GraphStateException {
    return new TransportationSubGraph()
        .transporationSubGraph(
            graphExecutorService,
            transportationCollectorNode,
            transportationDomainSplitPreferencesNode,
            flightAgentNode,
            driveAgentNode,
            bicycleAgentNode,
            transitAgentNode,
            walkAgentNode,
            checkpointSaver);
  }

  @Bean
  public CompiledGraph<ActivitiesSubGraph.ActivitiesSubGraphState> activitiesSubGraph(
      ExecutorService executorService,
      ActivityClassifierNode activityClassifierNode,
      ActivitiesSubAgentsNode activitiesSubAgentsNode,
      BaseCheckpointSaver checkpointSaver)
      throws GraphStateException {
    return new ActivitiesSubGraph()
        .activitiesSubGraph(
            executorService, activityClassifierNode, activitiesSubAgentsNode, checkpointSaver);
  }
}
